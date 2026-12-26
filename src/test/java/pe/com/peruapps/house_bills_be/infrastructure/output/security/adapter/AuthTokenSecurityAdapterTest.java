package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;
import pe.com.peruapps.house_bills_be.infrastructure.config.AuthSecurityProperties;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.RefreshTokenDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.repository.ReactiveRefreshTokenRepository;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class AuthTokenSecurityAdapterTest {

  private static final String SECRET = "test-secret-key-with-at-least-32-bytes!!";

  @Mock private ReactiveRefreshTokenRepository refreshTokenRepository;

  private final RefreshTokenGenerator refreshTokenGenerator = new RefreshTokenGenerator();
  private final SecretKeySpec key =
      new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
  private AuthTokenSecurityAdapter adapter;

  @BeforeEach
  void setUp() {
    var properties =
        new AuthSecurityProperties(
            new AuthSecurityProperties.Jwt(
                SECRET, "house-bills-be", Duration.ofMinutes(15), Duration.ofDays(7)),
            new AuthSecurityProperties.Login(5, Duration.ofMinutes(15), Duration.ofMinutes(15)),
            null);
    var encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
    adapter =
        new AuthTokenSecurityAdapter(
            encoder, refreshTokenRepository, refreshTokenGenerator, properties, Clock.systemUTC());
  }

  @Test
  void shouldIssueSignedAccessTokenAndStoreOnlyTheRefreshTokenDigest() {
    // given
    var user =
        User.createUser(
            "Ana", "Perez", new Email("ana@mail.com"), "ana", new PhoneNumber("+51987654321"),
            "hash", Role.ADMIN);
    when(refreshTokenRepository.insert(any(RefreshTokenDocument.class)))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    var stored = ArgumentCaptor.forClass(RefreshTokenDocument.class);
    var decoder = NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();

    // when
    var tokens = adapter.issue(user).block();

    // then
    verify(refreshTokenRepository).insert(stored.capture());
    StepVerifier.create(decoder.decode(tokens.accessToken()))
        .assertNext(
            jwt ->
                assertAll(
                    () -> assertEquals(user.getId().value(), jwt.getSubject()),
                    () -> assertEquals("ADMIN", jwt.getClaimAsString("role")),
                    () -> assertEquals("house-bills-be", jwt.getClaimAsString("iss"))))
        .verifyComplete();
    assertAll(
        () -> assertNotEquals(tokens.refreshToken(), stored.getValue().tokenDigest()),
        () ->
            assertEquals(
                refreshTokenGenerator.digest(tokens.refreshToken()), stored.getValue().tokenDigest()),
        () -> assertEquals(user.getId().value(), stored.getValue().userId()),
        () -> assertEquals(stored.getValue().expiresAt(), tokens.refreshTokenExpiresAt()));
  }

  @Test
  void shouldConsumeActiveRefreshTokenAndReturnItsUser() {
    // given
    var digest = refreshTokenGenerator.digest("raw-token");
    var document =
        new RefreshTokenDocument("id", "user-1", digest, Clock.systemUTC().instant(), false);
    when(refreshTokenRepository.findByTokenDigest(digest)).thenReturn(Mono.just(document));
    when(refreshTokenRepository.revokeIfActive(eq(digest), any())).thenReturn(Mono.just(1L));

    // when
    var result = adapter.consume("raw-token");

    // then
    StepVerifier.create(result).expectNext(new Id("user-1")).verifyComplete();
  }

  @Test
  void shouldRejectTokenAlreadyUsedRevokedOrExpired() {
    // given
    var digest = refreshTokenGenerator.digest("raw-token");
    var document =
        new RefreshTokenDocument("id", "user-1", digest, Clock.systemUTC().instant(), true);
    when(refreshTokenRepository.findByTokenDigest(digest)).thenReturn(Mono.just(document));
    when(refreshTokenRepository.revokeIfActive(eq(digest), any())).thenReturn(Mono.just(0L));

    // when
    var result = adapter.consume("raw-token");

    // then
    StepVerifier.create(result).expectError(InvalidRefreshTokenException.class).verify();
  }

  @Test
  void shouldRejectUnknownRefreshToken() {
    // given
    when(refreshTokenRepository.findByTokenDigest(refreshTokenGenerator.digest("raw-token")))
        .thenReturn(Mono.empty());

    // when
    var result = adapter.consume("raw-token");

    // then
    StepVerifier.create(result).expectError(InvalidRefreshTokenException.class).verify();
  }

  @Test
  void shouldResolveActiveRefreshTokenWithoutRevokingIt() {
    // given
    var digest = refreshTokenGenerator.digest("raw-token");
    var document =
        new RefreshTokenDocument("id", "user-1", digest, Clock.systemUTC().instant(), false);
    when(refreshTokenRepository.findActiveByTokenDigest(eq(digest), any()))
        .thenReturn(Mono.just(document));

    // when
    var result = adapter.resolve("raw-token");

    // then
    StepVerifier.create(result).expectNext(new Id("user-1")).verifyComplete();
    verify(refreshTokenRepository, never()).revokeIfActive(any(), any());
  }

  @Test
  void shouldRejectResolvingUnknownRevokedOrExpiredRefreshToken() {
    // given
    var digest = refreshTokenGenerator.digest("raw-token");
    when(refreshTokenRepository.findActiveByTokenDigest(eq(digest), any()))
        .thenReturn(Mono.empty());

    // when
    var result = adapter.resolve("raw-token");

    // then
    StepVerifier.create(result).expectError(InvalidRefreshTokenException.class).verify();
  }
}
