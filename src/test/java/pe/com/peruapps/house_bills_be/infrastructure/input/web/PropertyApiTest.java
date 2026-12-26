package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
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
import pe.com.peruapps.house_bills_be.application.command.CreatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.query.SearchPropertyQuery;
import pe.com.peruapps.house_bills_be.application.use_case.CreatePropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.DeactivatePropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.DeletePropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.GetPropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.SearchPropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.UpdatePropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPropertyException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class PropertyApiTest {

  private static final String PROPERTIES = "/api/v1/properties";
  private static final String BODY = """
      {"name": "Tower", "address": "Main St 1", "description": "Downtown"}
      """;

  @Autowired private ApplicationContext context;
  @Autowired private JwtEncoder jwtEncoder;

  @MockitoBean private CreatePropertyUseCase createPropertyUseCase;
  @MockitoBean private SearchPropertyUseCase searchPropertyUseCase;
  @MockitoBean private GetPropertyUseCase getPropertyUseCase;
  @MockitoBean private UpdatePropertyUseCase updatePropertyUseCase;
  @MockitoBean private DeactivatePropertyUseCase deactivatePropertyUseCase;
  @MockitoBean private DeletePropertyUseCase deletePropertyUseCase;

  private WebTestClient client;
  private Property tower;

  @BeforeEach
  void setUp() {
    client = WebTestClient.bindToApplicationContext(context).build();
    tower = Property.create("Tower", "Main St 1", "Downtown", new Id("user-id"), null);
  }

  private String bearer(Role role) {
    var now = Instant.now();
    var claims = JwtClaimsSet.builder().issuer("house-bills-be").subject("user-id").issuedAt(now)
        .expiresAt(now.plus(15, ChronoUnit.MINUTES)).claim("role", role.name()).build();
    return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
  }

  private String one() {
    return PROPERTIES + "/" + tower.getId().value();
  }

  @Test
  void anAdminCreatesAProperty() {
    // given
    when(createPropertyUseCase.execute(any())).thenReturn(Mono.just(tower));

    // when / then
    client.post().uri(PROPERTIES).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY)
        .exchange()
        .expectStatus().isCreated()
        .expectHeader().valueEquals(HttpHeaders.LOCATION, one())
        .expectBody()
        .jsonPath("$.id").isEqualTo(tower.getId().value())
        .jsonPath("$.name").isEqualTo("Tower")
        .jsonPath("$.adminId").isEqualTo("user-id")
        .jsonPath("$.active").isEqualTo(true)
        .jsonPath("$.deleted").isEqualTo(false);
    verify(createPropertyUseCase).execute(new CreatePropertyCommand("Tower", "Main St 1", "Downtown"));
  }

  @Test
  void aRuleViolationAnswersBadRequestWithItsReason() {
    // given
    when(createPropertyUseCase.execute(any()))
        .thenReturn(Mono.error(new InvalidPropertyException("The property address is required")));

    // when / then
    client.post().uri(PROPERTIES).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY)
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("The property address is required");
  }

  @Test
  void theListPassesTheSearchFilters() {
    // given
    when(searchPropertyUseCase.search(any())).thenReturn(Flux.just(tower));

    // when
    client.get().uri(PROPERTIES + "?search=tow&active=false&includeDeleted=true")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange()
        .expectStatus().isOk()
        .expectBody().jsonPath("$.length()").isEqualTo(1).jsonPath("$[0].name").isEqualTo("Tower");

    // then
    verify(searchPropertyUseCase).search(new SearchPropertyQuery("tow", false, true));
  }

  @Test
  void theListDefaultsToActiveAndNotDeleted() {
    // given
    when(searchPropertyUseCase.search(any())).thenReturn(Flux.empty());

    // when
    client.get().uri(PROPERTIES).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isOk().expectBody().jsonPath("$.length()").isEqualTo(0);

    // then
    var query = ArgumentCaptor.forClass(SearchPropertyQuery.class);
    verify(searchPropertyUseCase).search(query.capture());
    assertEquals(new SearchPropertyQuery("", true, false), query.getValue());
  }

  @Test
  void aFilterThatIsNotABooleanIsRejected() {
    client.get().uri(PROPERTIES + "?active=maybe").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isBadRequest();
    verifyNoInteractions(searchPropertyUseCase);
  }

  @Test
  void aDeletedPropertyIsReadableAndShowsDeleted() {
    // given
    tower.delete(new Id("user-id"), Instant.parse("2026-12-26T10:00:00Z"));
    when(getPropertyUseCase.execute(tower.getId())).thenReturn(Mono.just(tower));

    // when / then
    client.get().uri(one()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isOk().expectBody().jsonPath("$.deleted").isEqualTo(true);
  }

  @Test
  void aPropertyIDoNotAdministerAnswersNotFound() {
    // given
    when(getPropertyUseCase.execute(new Id("other"))).thenReturn(Mono.error(new PropertyNotFoundException()));

    // when / then
    client.get().uri(PROPERTIES + "/other").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isNotFound().expectBody().jsonPath("$.detail").isEqualTo("Property not found");
  }

  @Test
  void anAdminEditsAProperty() {
    // given
    when(updatePropertyUseCase.execute(any())).thenReturn(Mono.just(tower));

    // when
    client.put().uri(one()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY)
        .exchange().expectStatus().isOk().expectBody().jsonPath("$.id").isEqualTo(tower.getId().value());

    // then
    verify(updatePropertyUseCase).execute(new UpdatePropertyCommand(tower.getId(), "Tower", "Main St 1", "Downtown"));
  }

  @Test
  void anAdminDeactivatesAProperty() {
    // given
    tower.deactivate();
    when(deactivatePropertyUseCase.execute(tower.getId())).thenReturn(Mono.just(tower));

    // when / then
    client.post().uri(one() + "/deactivation").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isOk().expectBody().jsonPath("$.active").isEqualTo(false);
  }

  @Test
  void anAdminDeletesAProperty() {
    // given
    when(deletePropertyUseCase.execute(tower.getId())).thenReturn(Mono.empty());

    // when / then
    client.delete().uri(one()).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange().expectStatus().isNoContent();
    verify(deletePropertyUseCase).execute(tower.getId());
  }

  @Test
  void aTenantCannotManageProperties() {
    client.get().uri(PROPERTIES).header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .exchange().expectStatus().isForbidden();
    verifyNoInteractions(searchPropertyUseCase);
  }

  @Test
  void anAnonymousRequestIsRejected() {
    client.get().uri(PROPERTIES).exchange().expectStatus().isUnauthorized();
    verifyNoInteractions(searchPropertyUseCase);
  }
}
