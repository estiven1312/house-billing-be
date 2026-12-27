package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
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
import pe.com.peruapps.house_bills_be.application.command.CreateBillCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdateBillCommand;
import pe.com.peruapps.house_bills_be.application.use_case.CreateBillUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.DeleteBillUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.GetBillUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.ListBillsUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateBillResult;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateBillUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class BillTemplateApiTest {

  private static final String BILLS = "/api/v1/properties/property-1/bills";
  private static final String BODY = """
      {"name": "Light", "description": "Monthly light",
       "type": {"label": "Electricity", "description": "Power", "unit": "kWh"},
       "items": [
         {"label": "Energy", "chargeType": "PER_CONSUME", "feeMode": "FIXED", "feeAmount": "0.85"},
         {"id": "item-9", "label": "Common lighting", "chargeType": "PER_TENANT", "feeMode": "VARIABLE"}
       ]%s}
      """;

  @Autowired private ApplicationContext context;
  @Autowired private JwtEncoder jwtEncoder;

  @MockitoBean private CreateBillUseCase createBillUseCase;
  @MockitoBean private ListBillsUseCase listBillsUseCase;
  @MockitoBean private GetBillUseCase getBillUseCase;
  @MockitoBean private DeleteBillUseCase deleteBillUseCase;
  @MockitoBean private UpdateBillUseCase updateBillUseCase;

  private WebTestClient client;
  private Bill bill;

  @BeforeEach
  void setUp() {
    client = WebTestClient.bindToApplicationContext(context).build();
    bill = Bill.create(new Id("property-1"), "Light", "Monthly light", new BillType("Electricity", "Power", "kWh"),
        List.of(BillItem.create("", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.85")),
            BillItem.create("", "Common lighting", ChargeType.PER_TENANT, FeeMode.VARIABLE, null)));
  }

  private String bearer(Role role) {
    var now = Instant.now();
    var claims = JwtClaimsSet.builder().issuer("house-bills-be").subject("user-id").issuedAt(now)
        .expiresAt(now.plus(15, ChronoUnit.MINUTES)).claim("role", role.name()).build();
    return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
  }

  @Test
  void anAdminCreatesATemplate() {
    // given
    when(createBillUseCase.execute(any())).thenReturn(Mono.just(bill));

    // when / then
    client.post().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY.formatted(""))
        .exchange()
        .expectStatus().isCreated()
        .expectHeader().valueEquals(HttpHeaders.LOCATION, BILLS + "/" + bill.getId().value())
        .expectBody()
        .jsonPath("$.id").isEqualTo(bill.getId().value())
        .jsonPath("$.propertyId").isEqualTo("property-1")
        .jsonPath("$.type.unit").isEqualTo("kWh")
        .jsonPath("$.items[0].id").isEqualTo(bill.getStructureOfItems().getFirst().getId().value())
        .jsonPath("$.items[0].feeAmount").isEqualTo("0.85")
        .jsonPath("$.items[1].chargeType").isEqualTo("PER_TENANT")
        .jsonPath("$.items[1].feeAmount").isEqualTo("0");
    var command = ArgumentCaptor.forClass(CreateBillCommand.class);
    verify(createBillUseCase).execute(command.capture());
    var items = command.getValue().items();
    assertAll(
        () -> assertEquals(new Id("property-1"), command.getValue().propertyId()),
        () -> assertEquals(new BillType("Electricity", "Power", "kWh"), command.getValue().type()),
        () -> assertEquals(new BigDecimal("0.85"), items.get(0).feeAmount()),
        () -> assertEquals(null, items.get(1).feeAmount()),
        () -> assertEquals(FeeMode.VARIABLE, items.get(1).feeMode()));
  }

  @Test
  void aRuleViolationAnswersBadRequestWithItsReason() {
    // given
    when(createBillUseCase.execute(any()))
        .thenReturn(Mono.error(new InvalidBillException("A FIXED fee amount must be greater than 0")));

    // when / then
    client.post().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY.formatted(""))
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("A FIXED fee amount must be greater than 0");
  }

  @Test
  void aFeeAmountThatIsNotANumberIsRejectedBeforeTheUseCase() {
    // when / then
    client.post().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(BODY.formatted("").replace("\"0.85\"", "\"-1\""))
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.errors['items[0].feeAmount']").isEqualTo("must be a non-negative number");
    verifyNoInteractions(createBillUseCase);
  }

  @Test
  void aTypeInvalidForTheDomainAnswersBadRequestWithItsReason() {
    // when / then
    client.post().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(BODY.formatted("").replace("\"description\": \"Power\"", "\"description\": \"\""))
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("The bill type description is required");
    verifyNoInteractions(createBillUseCase);
  }

  @Test
  void aPropertyIDoNotAdministerAnswersNotFound() {
    // given
    when(listBillsUseCase.execute(new Id("property-1"), false)).thenReturn(Flux.error(new PropertyNotFoundException()));

    // when / then
    client.get().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange()
        .expectStatus().isNotFound()
        .expectBody().jsonPath("$.detail").isEqualTo("Property not found");
  }

  @Test
  void anAdminListsTheTemplates() {
    // given
    when(listBillsUseCase.execute(new Id("property-1"), false)).thenReturn(Flux.just(bill));

    // when / then
    client.get().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.length()").isEqualTo(1)
        .jsonPath("$[0].name").isEqualTo("Light")
        .jsonPath("$[0].items.length()").isEqualTo(2);
  }

  @Test
  void anAdminReadsATemplateAndAMissingOneIsNotFound() {
    // given
    when(getBillUseCase.execute(new Id("property-1"), bill.getId())).thenReturn(Mono.just(bill));
    when(getBillUseCase.execute(new Id("property-1"), new Id("missing"))).thenReturn(Mono.error(new BillNotFoundException()));

    // when / then
    client.get().uri(BILLS + "/" + bill.getId().value()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isOk().expectBody().jsonPath("$.id").isEqualTo(bill.getId().value());
    client.get().uri(BILLS + "/missing").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isNotFound().expectBody().jsonPath("$.detail").isEqualTo("Bill not found");
  }

  @Test
  void anAdminEditsATemplateAndAppliesItToOpenPeriods() {
    // given
    var open = BillMonthly.create(bill, YearMonth.of(2026, 12));
    when(updateBillUseCase.execute(any())).thenReturn(Mono.just(new UpdateBillResult(bill, List.of(open))));

    // when / then
    client.put().uri(BILLS + "/" + bill.getId().value()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY.formatted(", \"applyToOpenPeriods\": true"))
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.id").isEqualTo(bill.getId().value())
        .jsonPath("$.updatedPeriods[0].billingPeriodId").isEqualTo(open.getId().value())
        .jsonPath("$.updatedPeriods[0].billingPeriod").isEqualTo("2026-12");
    var command = ArgumentCaptor.forClass(UpdateBillCommand.class);
    verify(updateBillUseCase).execute(command.capture());
    assertAll(
        () -> assertEquals(bill.getId(), command.getValue().billId()),
        () -> assertTrue(command.getValue().applyToOpenPeriods()),
        () -> assertEquals(new Id("item-9"), command.getValue().items().get(1).id().orElseThrow()),
        () -> assertTrue(command.getValue().items().get(0).id().isEmpty()));
  }

  @Test
  void anEditDoesNotTouchOpenPeriodsUnlessAsked() {
    // given
    when(updateBillUseCase.execute(any())).thenReturn(Mono.just(new UpdateBillResult(bill, List.of())));

    // when
    client.put().uri(BILLS + "/" + bill.getId().value()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY.formatted(""))
        .exchange()
        .expectStatus().isOk()
        .expectBody().jsonPath("$.updatedPeriods.length()").isEqualTo(0);

    // then
    var command = ArgumentCaptor.forClass(UpdateBillCommand.class);
    verify(updateBillUseCase).execute(command.capture());
    assertEquals(false, command.getValue().applyToOpenPeriods());
  }

  @Test
  void aTenantCannotManageTemplates() {
    client.get().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT)).exchange().expectStatus().isForbidden();
    verifyNoInteractions(listBillsUseCase);
  }

  @Test
  void anAnonymousRequestIsRejected() {
    client.get().uri(BILLS).exchange().expectStatus().isUnauthorized();
    verifyNoInteractions(listBillsUseCase);
  }

  @Test
  void anAdminDeletesATemplate() {
    // given
    when(deleteBillUseCase.execute(new Id("property-1"), new Id("bill-1"))).thenReturn(Mono.empty());

    // when / then
    client.delete().uri(BILLS + "/bill-1").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isNoContent().expectBody().isEmpty();
    verify(deleteBillUseCase).execute(new Id("property-1"), new Id("bill-1"));
  }

  @Test
  void deletingAMissingTemplateAnswersNotFoundAndATenantIsForbidden() {
    // given
    when(deleteBillUseCase.execute(any(), any())).thenReturn(Mono.error(new BillNotFoundException()));

    // when / then
    client.delete().uri(BILLS + "/bill-1").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isNotFound();
    client.delete().uri(BILLS + "/bill-1").header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .exchange().expectStatus().isForbidden();
  }

  @Test
  void theListReturnsDeletedTemplatesOnlyWhenAsked() {
    // given
    var deleted = Bill.reconstitute(new Id("bill-2"), new Id("property-1"), "Old", "Old light", bill.getType(),
        bill.getStructureOfItems(), Instant.parse("2026-12-26T10:00:00Z"), new Id("user-id"));
    when(listBillsUseCase.execute(new Id("property-1"), false)).thenReturn(Flux.just(bill));
    when(listBillsUseCase.execute(new Id("property-1"), true)).thenReturn(Flux.just(bill, deleted));

    // when / then
    client.get().uri(BILLS).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isOk()
        .expectBody().jsonPath("$.length()").isEqualTo(1).jsonPath("$[0].deleted").isEqualTo(false);
    client.get().uri(BILLS + "?includeDeleted=true").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isOk()
        .expectBody().jsonPath("$.length()").isEqualTo(2).jsonPath("$[1].deleted").isEqualTo(true);
    client.get().uri(BILLS + "?includeDeleted=maybe").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isBadRequest();
  }
}
