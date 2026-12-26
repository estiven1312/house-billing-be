package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.config.AuthSecurityProperties;
import pe.com.peruapps.house_bills_be.infrastructure.config.SecurityConfig;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.RefreshTokenDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.repository.ReactiveRefreshTokenRepository;
import reactor.core.publisher.Mono;

/** JWT access tokens plus opaque refresh tokens stored as digests in MongoDB. */
@Component
@RequiredArgsConstructor
public class AuthTokenSecurityAdapter implements AuthTokenPort {

  private static final JwsHeader JWS_HEADER = JwsHeader.with(MacAlgorithm.HS256).build();

  private final JwtEncoder jwtEncoder;
  private final ReactiveRefreshTokenRepository refreshTokenRepository;
  private final RefreshTokenGenerator refreshTokenGenerator;
  private final AuthSecurityProperties properties;
  private final Clock clock;

  @Override
  public Mono<AuthTokens> issue(User user) {
    return Mono.fromSupplier(clock::instant)
        .flatMap(now -> Mono.zip(accessToken(user, now), refreshToken(user, now)))
        .map(
            tokens ->
                new AuthTokens(
                    tokens.getT1().value(),
                    tokens.getT1().expiresAt(),
                    tokens.getT2().value(),
                    tokens.getT2().expiresAt()));
  }

  @Override
  public Mono<Id> resolve(String refreshToken) {
    return Mono.fromSupplier(() -> refreshTokenGenerator.digest(refreshToken))
        .flatMap(digest -> refreshTokenRepository.findActiveByTokenDigest(digest, clock.instant()))
        .map(session -> new Id(session.userId()))
        .switchIfEmpty(Mono.error(InvalidRefreshTokenException::new));
  }

  /** A refresh token can be used only once: the atomic revoke decides which caller wins. */
  @Override
  public Mono<Id> consume(String refreshToken) {
    return Mono.fromSupplier(() -> refreshTokenGenerator.digest(refreshToken))
        .flatMap(
            digest ->
                refreshTokenRepository
                    .findByTokenDigest(digest)
                    .flatMap(session -> revokeIfActive(digest).map(revoked -> session)))
        .map(session -> new Id(session.userId()))
        .switchIfEmpty(Mono.error(InvalidRefreshTokenException::new));
  }

  @Override
  public Mono<Void> revoke(String refreshToken) {
    return Mono.fromSupplier(() -> refreshTokenGenerator.digest(refreshToken))
        .flatMap(refreshTokenRepository::revokeByTokenDigest)
        .then();
  }

  @Override
  public Mono<Void> revokeAll(Id userId) {
    return refreshTokenRepository.revokeAllByUserId(userId.value()).then();
  }

  /** Completes with a value only when this call revoked the token; empty otherwise. */
  private Mono<Long> revokeIfActive(String digest) {
    return refreshTokenRepository
        .revokeIfActive(digest, clock.instant())
        .filter(revoked -> revoked == 1);
  }

  private Mono<IssuedToken> accessToken(User user, Instant now) {
    return Mono.fromSupplier(() -> accessTokenClaims(user, now))
        .map(claims -> jwtEncoder.encode(JwtEncoderParameters.from(JWS_HEADER, claims)))
        .map(jwt -> new IssuedToken(jwt.getTokenValue(), jwt.getExpiresAt()));
  }

  private JwtClaimsSet accessTokenClaims(User user, Instant now) {
    var jwt = properties.jwt();
    return JwtClaimsSet.builder()
        .issuer(jwt.issuer())
        .subject(user.getId().value())
        .issuedAt(now)
        .expiresAt(now.plus(jwt.accessTokenValidity()))
        .claim(SecurityConfig.ROLE_CLAIM, user.getRole().name())
        .build();
  }

  /** Stores only the digest; the raw token is returned to the client once. */
  private Mono<IssuedToken> refreshToken(User user, Instant now) {
    return Mono.fromSupplier(refreshTokenGenerator::generate)
        .flatMap(
            rawToken ->
                refreshTokenRepository
                    .insert(newSession(user, rawToken, now))
                    .map(saved -> new IssuedToken(rawToken, saved.expiresAt())));
  }

  private RefreshTokenDocument newSession(User user, String rawToken, Instant now) {
    return new RefreshTokenDocument(
        UUID.randomUUID().toString(),
        user.getId().value(),
        refreshTokenGenerator.digest(rawToken),
        now.plus(properties.jwt().refreshTokenValidity()),
        false);
  }

  private record IssuedToken(String value, Instant expiresAt) {
    @Override
    public String toString() {
      return "IssuedToken[value=****, expiresAt=" + expiresAt + "]";
    }
  }
}
