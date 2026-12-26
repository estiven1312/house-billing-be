package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import pe.com.peruapps.house_bills_be.application.command.RegisterTenantCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdateTenantCommand;
import pe.com.peruapps.house_bills_be.application.result.OpenPeriod;
import pe.com.peruapps.house_bills_be.application.result.RegisteredTenant;
import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.application.use_case.GetTenantUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.ListTenantsUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterTenantUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateTenantUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidTenantException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantAlreadyRegisteredException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantNotFoundException;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class TenantApiTest {

  private static final String PASSWORD = "generated-for-tests";
  private static final String BODY = """
      {"name": "Ana", "lastName": "Perez", "email": "ana@mail.com", "phoneNumber": "+51987654321",
       "documentType": "NATIONAL_ID", "documentNumber": "12345678", "moveInDate": "2026-12-01"}
      """;
  private static final String EDIT_BODY = """
      {"documentType": "PASSPORT", "documentNumber": "P-777", "moveInDate": "2026-12-01", "moveOutDate": "2027-06-30"}
      """;

  @Autowired private ApplicationContext context;
  @Autowired private JwtEncoder jwtEncoder;

  @MockitoBean private RegisterTenantUseCase registerTenantUseCase;
  @MockitoBean private ListTenantsUseCase listTenantsUseCase;
  @MockitoBean private GetTenantUseCase getTenantUseCase;
  @MockitoBean private UpdateTenantUseCase updateTenantUseCase;

  private WebTestClient client;
  private Id propertyId;
  private User user;
  private Tenant tenant;
  private String tenants;

  @BeforeEach
  void setUp() {
    client = WebTestClient.bindToApplicationContext(context).build();
    propertyId = new Id("property-1");
    user = User.createUser("Ana", "Perez", new Email("ana@mail.com"), "aperez-ab12", new PhoneNumber("+51987654321"),
        "hash", Role.TENANT);
    tenant = Tenant.createTenant(propertyId, user.getId(), true, LocalDate.of(2026, 12, 1), null, "12345678",
        TypeIdentifierDocument.NATIONAL_ID);
    tenants = "/api/v1/properties/property-1/tenants";
  }

  private String bearer(Role role) {
    var now = Instant.now();
    var claims = JwtClaimsSet.builder().issuer("house-bills-be").subject("user-id").issuedAt(now)
        .expiresAt(now.plus(15, ChronoUnit.MINUTES)).claim("role", role.name()).build();
    return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
  }

  private WebTestClient.RequestBodySpec post() {
    return client.post().uri(tenants).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON);
  }

  @Test
  void aRegistrationAnswersTheTenantItsAccountThePasswordOnceAndTheOpenPeriods() {
    // given
    var period = new OpenPeriod(new Id("bm-1"), "Electricity", YearMonth.of(2026, 12));
    when(registerTenantUseCase.execute(any()))
        .thenReturn(Mono.just(new RegisteredTenant(tenant, user, PASSWORD, List.of(period))));

    // when / then
    post().bodyValue(BODY).exchange()
        .expectStatus().isCreated()
        .expectHeader().valueEquals(HttpHeaders.LOCATION, tenants + "/" + tenant.getId().value())
        .expectBody()
        .jsonPath("$.id").isEqualTo(tenant.getId().value())
        .jsonPath("$.userId").isEqualTo(user.getId().value())
        .jsonPath("$.userName").isEqualTo("aperez-ab12")
        .jsonPath("$.initialPassword").isEqualTo(PASSWORD)
        .jsonPath("$.name").isEqualTo("Ana")
        .jsonPath("$.documentType").isEqualTo("NATIONAL_ID")
        .jsonPath("$.documentNumber").isEqualTo("12345678")
        .jsonPath("$.moveInDate").isEqualTo("2026-12-01")
        .jsonPath("$.active").isEqualTo(true)
        .jsonPath("$.openPeriodsWithoutTenant[0].billingPeriodId").isEqualTo("bm-1")
        .jsonPath("$.openPeriodsWithoutTenant[0].billName").isEqualTo("Electricity")
        .jsonPath("$.openPeriodsWithoutTenant[0].billingPeriod").isEqualTo("2026-12");
    verify(registerTenantUseCase).execute(new RegisterTenantCommand(
        propertyId, "Ana", "Perez", "ana@mail.com", "+51987654321", TypeIdentifierDocument.NATIONAL_ID, "12345678",
        LocalDate.of(2026, 12, 1), null));
  }

  @Test
  void theRegistrationResultNeverShowsThePasswordInItsStringForm() {
    // given
    var registered = new RegisteredTenant(tenant, user, PASSWORD, List.of());

    // then
    assertFalse(registered.toString().contains(PASSWORD));
    assertEquals(PASSWORD, registered.initialPassword());
  }

  @Test
  void aDuplicateDocumentAnswersConflict() {
    // given
    when(registerTenantUseCase.execute(any())).thenReturn(Mono.error(new TenantAlreadyRegisteredException()));

    // when / then
    post().bodyValue(BODY).exchange().expectStatus().isEqualTo(409)
        .expectBody().jsonPath("$.detail").isEqualTo("This document is already an active tenant of the property");
  }

  @Test
  void aPropertyNotAdministeredAnswersNotFoundOnEveryRoute() {
    // given
    when(registerTenantUseCase.execute(any())).thenReturn(Mono.error(new PropertyNotFoundException()));
    when(listTenantsUseCase.execute(any())).thenReturn(Flux.error(new PropertyNotFoundException()));
    when(getTenantUseCase.execute(any(), any())).thenReturn(Mono.error(new PropertyNotFoundException()));
    when(updateTenantUseCase.execute(any())).thenReturn(Mono.error(new PropertyNotFoundException()));

    // when / then
    post().bodyValue(BODY).exchange().expectStatus().isNotFound();
    client.get().uri(tenants).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)).exchange().expectStatus().isNotFound();
    client.get().uri(tenants + "/t1").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)).exchange().expectStatus().isNotFound();
    client.put().uri(tenants + "/t1").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(EDIT_BODY).exchange().expectStatus().isNotFound();
  }

  @Test
  void missingDataAnswersBadRequestAndNothingRuns() {
    // when / then
    post().bodyValue("""
        {"name": "", "lastName": "Perez", "email": "ana@mail.com", "phoneNumber": "+51987654321", "moveInDate": "2026-12-01"}
        """).exchange().expectStatus().isBadRequest()
        .expectBody().jsonPath("$.errors.name").exists().jsonPath("$.errors.documentType").exists()
        .jsonPath("$.errors.documentNumber").exists();
    verifyNoInteractions(registerTenantUseCase);
  }

  @Test
  void aRuleViolationAnswersBadRequestWithItsReason() {
    // given
    when(registerTenantUseCase.execute(any()))
        .thenReturn(Mono.error(new InvalidTenantException("The move-out date cannot be before the move-in date")));

    // when / then
    post().bodyValue(BODY).exchange().expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("The move-out date cannot be before the move-in date");
  }

  @Test
  void theRequestCannotCarryARoleUserIdUsernameOrPassword() {
    // given
    when(registerTenantUseCase.execute(any()))
        .thenReturn(Mono.just(new RegisteredTenant(tenant, user, PASSWORD, List.of())));

    // when
    post().bodyValue("""
        {"name": "Ana", "lastName": "Perez", "email": "ana@mail.com", "phoneNumber": "+51987654321",
         "documentType": "NATIONAL_ID", "documentNumber": "12345678", "moveInDate": "2026-12-01",
         "role": "ADMIN", "userId": "u", "userName": "root", "password": "x"}
        """).exchange().expectStatus().isCreated();

    // then: the command has no such fields, the use case decides role, username and password
    verify(registerTenantUseCase).execute(new RegisterTenantCommand(
        propertyId, "Ana", "Perez", "ana@mail.com", "+51987654321", TypeIdentifierDocument.NATIONAL_ID, "12345678",
        LocalDate.of(2026, 12, 1), null));
  }

  @Test
  void aRoleUserNamePasswordAndUserIdInTheBodyAreIgnoredByTheRegistration() {
    // given
    when(registerTenantUseCase.execute(any()))
        .thenReturn(Mono.just(new RegisteredTenant(tenant, user, PASSWORD, List.of())));

    // when / then: the account is the generated TENANT one, not what the body asked for
    post().bodyValue("""
        {"name": "Ana", "lastName": "Perez", "email": "ana@mail.com", "phoneNumber": "+51987654321",
         "documentType": "NATIONAL_ID", "documentNumber": "12345678", "moveInDate": "2026-12-01",
         "role": "ADMIN", "userName": "root", "password": "x", "userId": "u"}
        """).exchange().expectStatus().isCreated()
        .expectBody().jsonPath("$.userName").isEqualTo("aperez-ab12").jsonPath("$.userId").isEqualTo(user.getId().value());
    assertEquals(Role.TENANT, user.getRole());
  }

  @Test
  void aDocumentWithSpacesIsTheSameDocumentAndAnswersConflict() {
    // given
    when(registerTenantUseCase.execute(new RegisterTenantCommand(
            propertyId, "Ana", "Perez", "ana@mail.com", "+51987654321", TypeIdentifierDocument.NATIONAL_ID,
            " 12345678 ", LocalDate.of(2026, 12, 1), null)))
        .thenReturn(Mono.error(new TenantAlreadyRegisteredException()));

    // when / then
    post().bodyValue(BODY.replace("\"12345678\"", "\" 12345678 \"")).exchange().expectStatus().isEqualTo(409);
  }

  @Test
  void theListShowsEachTenantWithItsDocumentDatesAndStatus() {
    // given
    when(listTenantsUseCase.execute(propertyId)).thenReturn(Flux.just(new TenantDetails(tenant, user)));

    // when / then
    client.get().uri(tenants).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)).exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.length()").isEqualTo(1)
        .jsonPath("$[0].id").isEqualTo(tenant.getId().value())
        .jsonPath("$[0].userName").isEqualTo("aperez-ab12")
        .jsonPath("$[0].name").isEqualTo("Ana")
        .jsonPath("$[0].email").isEqualTo("ana@mail.com")
        .jsonPath("$[0].documentNumber").isEqualTo("12345678")
        .jsonPath("$[0].moveInDate").isEqualTo("2026-12-01")
        .jsonPath("$[0].moveOutDate").isEmpty()
        .jsonPath("$[0].active").isEqualTo(true)
        .jsonPath("$[0].initialPassword").doesNotExist();
  }

  @Test
  void oneTenantIsReadAndAnotherPropertysTenantIsNotFound() {
    // given
    when(getTenantUseCase.execute(propertyId, tenant.getId())).thenReturn(Mono.just(new TenantDetails(tenant, user)));
    when(getTenantUseCase.execute(propertyId, new Id("alien"))).thenReturn(Mono.error(new TenantNotFoundException()));

    // when / then
    client.get().uri(tenants + "/" + tenant.getId().value()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isOk().expectBody().jsonPath("$.id").isEqualTo(tenant.getId().value())
        .jsonPath("$.email").isEqualTo("ana@mail.com");
    client.get().uri(tenants + "/alien").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isNotFound().expectBody().jsonPath("$.detail").isEqualTo("Tenant not found");
  }

  @Test
  void anEditPassesTheDocumentAndDatesAndAnotherActiveDocumentIsAConflict() {
    // given
    tenant.update(TypeIdentifierDocument.PASSPORT, "P-777", LocalDate.of(2026, 12, 1), LocalDate.of(2027, 6, 30));
    var expected = new UpdateTenantCommand(propertyId, tenant.getId(), TypeIdentifierDocument.PASSPORT, "P-777",
        LocalDate.of(2026, 12, 1), LocalDate.of(2027, 6, 30));
    when(updateTenantUseCase.execute(expected)).thenReturn(Mono.just(new TenantDetails(tenant, user)));

    // when / then
    client.put().uri(tenants + "/" + tenant.getId().value()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(EDIT_BODY).exchange()
        .expectStatus().isOk()
        .expectBody().jsonPath("$.documentNumber").isEqualTo("P-777").jsonPath("$.moveOutDate").isEqualTo("2027-06-30");
    when(updateTenantUseCase.execute(expected)).thenReturn(Mono.error(new TenantAlreadyRegisteredException()));
    client.put().uri(tenants + "/" + tenant.getId().value()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(EDIT_BODY).exchange().expectStatus().isEqualTo(409);
  }

  @Test
  void onlyAnAdminMayUseTheTenantRoutes() {
    // when / then
    client.get().uri(tenants).header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT)).exchange().expectStatus().isForbidden();
    client.get().uri(tenants).exchange().expectStatus().isUnauthorized();
    verifyNoInteractions(listTenantsUseCase);
  }
}
