package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import pe.com.peruapps.house_bills_be.application.command.RegisterReadingCommand;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterReadingUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodClosedException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidReadingException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class ReadingApiTest {

  private static final String URI = "/api/v1/me/bills/tbm-1/reading";

  @Autowired private ApplicationContext context;
  @Autowired private JwtEncoder jwtEncoder;

  @MockitoBean private RegisterReadingUseCase registerReadingUseCase;

  private WebTestClient client;

  @BeforeEach
  void setUp() {
    client = WebTestClient.bindToApplicationContext(context).build();
  }

  private String bearer(Role role) {
    var now = Instant.now();
    var claims =
        JwtClaimsSet.builder()
            .issuer("house-bills-be")
            .subject("user-id")
            .issuedAt(now)
            .expiresAt(now.plus(15, ChronoUnit.MINUTES))
            .claim("role", role.name())
            .build();
    return "Bearer "
        + jwtEncoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
  }

  private WebTestClient.ResponseSpec put(Role role, String body) {
    return client.put().uri(URI)
        .header(HttpHeaders.AUTHORIZATION, bearer(role))
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(body)
        .exchange();
  }

  private static TenantBillMonthly billWithReading(String previous, String current) {
    var bill =
        TenantBillMonthly.create(
            new Id("bm-1"), new Id("tenant-1"), new BigDecimal(previous), null, null, null, null,
            null, List.of());
    bill.registerCurrentMonthMeasure(new BigDecimal(current));
    return bill;
  }

  @Test
  void aTenantSendsTheReadingOfTheirBill() {
    // given
    var bill = billWithReading("4000", "4186");
    when(registerReadingUseCase.execute(any())).thenReturn(Mono.just(bill));

    // when / then
    put(Role.TENANT, "{\"reading\": \"4186\"}")
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.tenantBillMonthlyId").isEqualTo(bill.getId().value())
        .jsonPath("$.previousReading").isEqualTo("4000")
        .jsonPath("$.previousReadingSource").isEqualTo("PREVIOUS_PERIOD")
        .jsonPath("$.currentReading").isEqualTo("4186")
        .jsonPath("$.consumption").isEqualTo("186")
        .jsonPath("$.status").isEqualTo("SENT");
    var command = ArgumentCaptor.forClass(RegisterReadingCommand.class);
    verify(registerReadingUseCase).execute(command.capture());
    assertEquals(new Id("tbm-1"), command.getValue().tenantBillMonthlyId());
    assertEquals(new BigDecimal("4186"), command.getValue().reading());
  }

  @Test
  void aReadingThatIsNotANumberIsRejectedBeforeTheUseCase() {
    // when / then
    put(Role.TENANT, "{\"reading\": \"41a6\"}")
        .expectStatus().isBadRequest()
        .expectBody()
        .jsonPath("$.errors.reading").isEqualTo("must be a non-negative number");
    verifyNoInteractions(registerReadingUseCase);
  }

  @Test
  void aMissingReadingIsRejectedBeforeTheUseCase() {
    // when / then
    put(Role.TENANT, "{}")
        .expectStatus().isBadRequest()
        .expectBody()
        .jsonPath("$.errors.reading").exists();
    verifyNoInteractions(registerReadingUseCase);
  }

  @Test
  void aReadingBelowThePreviousOneAnswersBadRequestWithItsReason() {
    // given
    when(registerReadingUseCase.execute(any()))
        .thenReturn(Mono.error(new InvalidReadingException(
            "The reading cannot be lower than the previous reading (4000)")));

    // when / then
    put(Role.TENANT, "{\"reading\": \"3999\"}")
        .expectStatus().isBadRequest()
        .expectBody()
        .jsonPath("$.detail").isEqualTo("The reading cannot be lower than the previous reading (4000)");
  }

  @Test
  void aClosedPeriodAnswersConflict() {
    // given
    when(registerReadingUseCase.execute(any()))
        .thenReturn(Mono.error(new BillingPeriodClosedException()));

    // when / then
    put(Role.TENANT, "{\"reading\": \"4186\"}")
        .expectStatus().isEqualTo(409)
        .expectBody()
        .jsonPath("$.detail").isEqualTo("The billing period is closed");
  }

  @Test
  void anotherTenantsBillAnswersNotFound() {
    // given
    when(registerReadingUseCase.execute(any()))
        .thenReturn(Mono.error(new TenantBillNotFoundException()));

    // when / then
    put(Role.TENANT, "{\"reading\": \"4186\"}")
        .expectStatus().isNotFound()
        .expectBody()
        .jsonPath("$.detail").isEqualTo("Tenant bill not found");
  }

  @Test
  void anAdminCannotUseTheTenantEndpoint() {
    // when / then
    put(Role.ADMIN, "{\"reading\": \"4186\"}").expectStatus().isForbidden();
    verifyNoInteractions(registerReadingUseCase);
  }

  @Test
  void anAnonymousRequestIsRejected() {
    // when / then
    client.put().uri(URI)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue("{\"reading\": \"4186\"}")
        .exchange()
        .expectStatus().isUnauthorized();
    verifyNoInteractions(registerReadingUseCase);
  }
}
