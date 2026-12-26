package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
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
import pe.com.peruapps.house_bills_be.application.query.DownloadTenantHistoryQuery;
import pe.com.peruapps.house_bills_be.application.query.TenantHistoryEntry;
import pe.com.peruapps.house_bills_be.application.use_case.DownloadTenantHistoryUseCase;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import reactor.core.publisher.Flux;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class HistoryApiTest {

  private static final String URI = "/api/v1/me/bills/history";
  private static final String HEADER =
      "billingMonth,billName,lastReading,currentReading,consumption,finalFee,amountStatus,paymentStatus,paidDate\r\n";

  @Autowired private ApplicationContext context;
  @Autowired private JwtEncoder jwtEncoder;

  @MockitoBean private DownloadTenantHistoryUseCase downloadTenantHistoryUseCase;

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

  private WebTestClient.RequestHeadersSpec<?> get(String query) {
    return client.get().uri(URI + query).header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT));
  }

  private static TenantHistoryEntry december() {
    return new TenantHistoryEntry(
        YearMonth.of(2026, 12),
        "Water",
        new BigDecimal("100"),
        new BigDecimal("160"),
        new BigDecimal("60"),
        new BigDecimal("42.50"),
        true,
        true,
        Instant.parse("2026-12-20T10:00:00Z"));
  }

  @Test
  void ac1_theHistoryIsDownloadedAsAttachedCsv() {
    // given
    when(downloadTenantHistoryUseCase.execute(any())).thenReturn(Flux.just(december()));

    // when / then
    get("?from=2026-01&to=2026-12")
        .exchange()
        .expectStatus().isOk()
        .expectHeader().contentType("text/csv")
        .expectHeader().valueEquals(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"history-2026-01-2026-12.csv\"")
        .expectBody(String.class)
        .isEqualTo(HEADER + "2026-12,Water,100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n");
  }

  @Test
  void ac2_theRangeIsPassedToTheUseCase() {
    // given
    when(downloadTenantHistoryUseCase.execute(any())).thenReturn(Flux.empty());

    // when
    get("?from=2026-01&to=2026-12").exchange().expectStatus().isOk();

    // then
    var query = ArgumentCaptor.forClass(DownloadTenantHistoryQuery.class);
    verify(downloadTenantHistoryUseCase).execute(query.capture());
    assertEquals(YearMonth.of(2026, 1), query.getValue().from());
    assertEquals(YearMonth.of(2026, 12), query.getValue().to());
  }

  @Test
  void ac3_noMonthlyBillsGiveOnlyTheHeaderAndTheFilenameUsesAll() {
    // given
    when(downloadTenantHistoryUseCase.execute(any())).thenReturn(Flux.empty());

    // when / then
    get("")
        .exchange()
        .expectStatus().isOk()
        .expectHeader().valueEquals(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"history-all.csv\"")
        .expectBody(String.class)
        .isEqualTo(HEADER);
  }

  @Test
  void ac5_fromAfterToIsRejectedWith400AndTheUseCaseIsNeverCalled() {
    // when / then
    get("?from=2027-01&to=2026-12")
        .exchange()
        .expectStatus().isBadRequest()
        .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.detail").isEqualTo("'from' must not be after 'to'");
    verifyNoInteractions(downloadTenantHistoryUseCase);
  }

  @Test
  void aMonthThatIsNotYearMonthIsRejectedWith400() {
    // when / then
    get("?from=2026-13")
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody()
        .jsonPath("$.detail").isEqualTo("'from' must be a month like 2026-12");
    verifyNoInteractions(downloadTenantHistoryUseCase);
  }

  @Test
  void aClientThatOnlyAcceptsJsonGets406() {
    // when / then
    get("").accept(MediaType.APPLICATION_JSON).exchange().expectStatus().isEqualTo(406);
    verifyNoInteractions(downloadTenantHistoryUseCase);
  }

  @Test
  void aClientThatAcceptsCsvGetsTheCsv() {
    // given
    when(downloadTenantHistoryUseCase.execute(any())).thenReturn(Flux.empty());

    // when / then
    get("").accept(MediaType.parseMediaType("text/csv")).exchange().expectStatus().isOk();
  }

  @Test
  void anAdminCannotUseTheTenantEndpoint() {
    // when / then
    client.get().uri(URI).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)).exchange()
        .expectStatus().isForbidden();
    verifyNoInteractions(downloadTenantHistoryUseCase);
  }

  @Test
  void anAnonymousRequestIsRejected() {
    // when / then
    client.get().uri(URI).exchange().expectStatus().isUnauthorized();
    verifyNoInteractions(downloadTenantHistoryUseCase);
  }
}
