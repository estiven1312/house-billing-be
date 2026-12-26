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
import org.mockito.ArgumentCaptor;
import pe.com.peruapps.house_bills_be.application.command.ChangeUserStatusCommand;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.command.LoginCommand;
import pe.com.peruapps.house_bills_be.application.command.LogoutCommand;
import pe.com.peruapps.house_bills_be.application.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.application.use_case.ChangeUserStatusUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.CreateUserUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.LoginUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.LogoutUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.RefreshSessionUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidCredentialsException;
import pe.com.peruapps.house_bills_be.domain.exception.UserAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;
import reactor.core.publisher.Mono;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class AuthApiTest {

  private static final String LOGIN_BODY =
      "{\"username\":\"ana\",\"password\":\"secret-password\"}";
  private static final String CREATE_USER_BODY =
      """
      {"name":"Ana","lastName":"Perez","email":"ana@mail.com",
       "phoneNumber":"+51987654321","password":"secret-password","role":"TENANT"}
      """;

  @Autowired private ApplicationContext context;
  @Autowired private JwtEncoder jwtEncoder;

  @MockitoBean private LoginUseCase loginUseCase;
  @MockitoBean private RefreshSessionUseCase refreshSessionUseCase;
  @MockitoBean private LogoutUseCase logoutUseCase;
  @MockitoBean private CreateUserUseCase createUserUseCase;
  @MockitoBean private ChangeUserStatusUseCase changeUserStatusUseCase;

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
            .subject("admin-id")
            .issuedAt(now)
            .expiresAt(now.plus(15, ChronoUnit.MINUTES))
            .claim("role", role.name())
            .build();
    var token =
        jwtEncoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    return "Bearer " + token;
  }

  @Test
  void shouldReturnTokensWithoutCachingOnValidLogin() {
    // given
    var tokens =
        new AuthTokens("access", Instant.parse("2026-12-20T10:15:00Z"), "refresh",
            Instant.parse("2026-12-27T10:00:00Z"));
    when(loginUseCase.execute(new LoginCommand("ana", "secret-password")))
        .thenReturn(Mono.just(tokens));

    // when / then
    client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .bodyValue(LOGIN_BODY).exchange()
        .expectStatus().isOk()
        .expectHeader().valueEquals(HttpHeaders.CACHE_CONTROL, "no-store")
        .expectBody()
        .jsonPath("$.accessToken").isEqualTo("access")
        .jsonPath("$.tokenType").isEqualTo("Bearer")
        .jsonPath("$.refreshToken").isEqualTo("refresh");
  }

  @Test
  void shouldRejectInvalidLoginBodyWithoutCallingTheUseCase() {
    // when / then
    client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .bodyValue("{\"username\":\"\",\"password\":\"\"}").exchange()
        .expectStatus().isBadRequest()
        .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody().jsonPath("$.errors.username").exists();
    verifyNoInteractions(loginUseCase);
  }

  @Test
  void shouldAnswerUnauthorizedOnInvalidCredentials() {
    // given
    when(loginUseCase.execute(any())).thenReturn(Mono.error(new InvalidCredentialsException()));

    // when / then
    client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .bodyValue(LOGIN_BODY).exchange()
        .expectStatus().isUnauthorized()
        .expectBody().jsonPath("$.detail").isEqualTo("Invalid email or password");
  }

  @Test
  void shouldAnswerLikeInvalidCredentialsWhileAccountIsLocked() {
    // given
    when(loginUseCase.execute(any()))
        .thenReturn(Mono.error(new AccountLockedException(Instant.now())));

    // when / then
    client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .bodyValue(LOGIN_BODY).exchange()
        .expectStatus().isUnauthorized()
        .expectBody().jsonPath("$.detail").isEqualTo("Invalid email or password");
  }

  @Test
  void shouldAnswerUnauthorizedOnInvalidRefreshToken() {
    // given
    when(refreshSessionUseCase.execute(any()))
        .thenReturn(Mono.error(new InvalidRefreshTokenException()));

    // when / then
    client.post().uri("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
        .bodyValue("{\"refreshToken\":\"old\"}").exchange()
        .expectStatus().isUnauthorized();
  }

  @Test
  void shouldRevokeRefreshTokenOnLogout() {
    // given
    when(logoutUseCase.execute(new LogoutCommand("refresh"))).thenReturn(Mono.empty());

    // when / then
    client.post().uri("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
        .bodyValue("{\"refreshToken\":\"refresh\"}").exchange()
        .expectStatus().isNoContent();
    verify(logoutUseCase).execute(new LogoutCommand("refresh"));
  }

  @Test
  void shouldRequireTokenForProtectedEndpointsWithProblemBody() {
    // when / then
    client.post().uri("/api/v1/users").contentType(MediaType.APPLICATION_JSON)
        .bodyValue(CREATE_USER_BODY).exchange()
        .expectStatus().isUnauthorized()
        .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
        .expectBody()
        .jsonPath("$.status").isEqualTo(401)
        .jsonPath("$.detail").isEqualTo("Authentication required")
        .jsonPath("$.instance").isEqualTo("/api/v1/users");
    verifyNoInteractions(createUserUseCase);
  }

  @Test
  void shouldRejectInvalidTokenWithProblemBody() {
    // when / then
    client.post().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
        .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE_USER_BODY).exchange()
        .expectStatus().isUnauthorized()
        .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status").isEqualTo(401)
        .jsonPath("$.detail").isEqualTo("Authentication required");
    verifyNoInteractions(createUserUseCase);
  }

  @Test
  void shouldForbidUserManagementToTenants() {
    // when / then
    client.post().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE_USER_BODY).exchange()
        .expectStatus().isForbidden()
        .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status").isEqualTo(403)
        .jsonPath("$.detail").isEqualTo("Access denied");
    verifyNoInteractions(createUserUseCase);
  }

  @Test
  void shouldCreateUserWhenAdmin() {
    // given
    var user =
        User.createUser(
            "Ana", "Perez", new Email("ana@mail.com"), "aperez-qx7k", new PhoneNumber("+51987654321"),
            "hash", Role.TENANT);
    var command = ArgumentCaptor.forClass(CreateUserCommand.class);
    when(createUserUseCase.execute(command.capture())).thenReturn(Mono.just(user));

    // when / then
    client.post().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE_USER_BODY).exchange()
        .expectStatus().isCreated()
        .expectHeader().location("/api/v1/users/" + user.getId().value())
        .expectBody()
        .jsonPath("$.id").isEqualTo(user.getId().value())
        .jsonPath("$.status").isEqualTo("ACTIVE")
        .jsonPath("$.userName").isEqualTo("aperez-qx7k")
        .jsonPath("$.passwordHash").doesNotExist();
    assertEquals(java.util.Optional.empty(), command.getValue().userName());
    assertEquals(java.util.Optional.empty(), command.getValue().propertyId());
  }

  @Test
  void shouldIgnoreAUsernameSentWhenCreatingAUser() {
    // given
    var user = User.createUser("Ana", "Perez", new Email("ana@mail.com"), "aperez-qx7k",
        new PhoneNumber("+51987654321"), "hash", Role.TENANT);
    var command = ArgumentCaptor.forClass(CreateUserCommand.class);
    when(createUserUseCase.execute(command.capture())).thenReturn(Mono.just(user));

    // when
    client.post().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(CREATE_USER_BODY.replace("\"email\":", "\"userName\":\"chosen\",\"email\":")).exchange()
        .expectStatus().isCreated();

    // then
    assertEquals(java.util.Optional.empty(), command.getValue().userName());
  }

  @Test
  void shouldRejectShortPassword() {
    // when / then
    client.post().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(CREATE_USER_BODY.replace("secret-password", "short")).exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.errors.password").exists();
    verifyNoInteractions(createUserUseCase);
  }

  @Test
  void shouldRejectPasswordLongerThan72BytesEvenWhenUnder72Characters() {
    // given: 40 two-byte characters = 80 bytes, which BCrypt would silently truncate
    var longPassword = "ñ".repeat(40);

    // when / then
    client.post().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(CREATE_USER_BODY.replace("secret-password", longPassword)).exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.errors.password").exists();
    verifyNoInteractions(createUserUseCase);
  }

  @Test
  void shouldRejectLoginPasswordLongerThan72Bytes() {
    // when / then
    client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .bodyValue(LOGIN_BODY.replace("secret-password", "ñ".repeat(40))).exchange()
        .expectStatus().isBadRequest();
    verifyNoInteractions(loginUseCase);
  }

  @Test
  void shouldAnswerConflictWhenNoFreeUsernameIsLeft() {
    // given
    when(createUserUseCase.execute(any())).thenReturn(Mono.error(new UserAlreadyExistsException()));

    // when / then
    client.post().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE_USER_BODY).exchange()
        .expectStatus().isEqualTo(409);
  }

  @Test
  void shouldChangeUserStatusWhenAdmin() {
    // given
    var command = ArgumentCaptor.forClass(ChangeUserStatusCommand.class);
    when(changeUserStatusUseCase.execute(command.capture())).thenReturn(Mono.empty());

    // when / then
    client.patch().uri("/api/v1/users/user-1/status")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"status\":\"BLOCKED\"}").exchange()
        .expectStatus().isNoContent();
    org.junit.jupiter.api.Assertions.assertEquals(
        new ChangeUserStatusCommand(new Id("user-1"), UserStatus.BLOCKED), command.getValue());
  }

  @Test
  void shouldHideIllegalArgumentMessagesBehindGenericBadRequest() {
    // given
    when(loginUseCase.execute(any()))
        .thenReturn(Mono.error(new IllegalArgumentException("Id must match ^[a-f0-9]{24}$")));

    // when / then
    client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .bodyValue(LOGIN_BODY).exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("Invalid request");
  }
}
