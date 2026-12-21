package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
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
import reactor.core.publisher.Mono;

/** JWT access tokens plus opaque refresh tokens stored as digests in MongoDB. */
@Component
@RequiredArgsConstructor
public class AuthTokenSecurityAdapter implements AuthTokenPort {

  private static final String TOKEN_DIGEST = "tokenDigest";
  private static final String REVOKED = "revoked";
  private static final JwsHeader JWS_HEADER = JwsHeader.with(MacAlgorithm.HS256).build();

  private final JwtEncoder jwtEncoder;
  private final ReactiveMongoTemplate mongoTemplate;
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

  /** Atomically revokes an active token, so a refresh token can be used only once. */
  @Override
  public Mono<Id> consume(String refreshToken) {
    return Mono.fromSupplier(() -> refreshTokenGenerator.digest(refreshToken))
        .map(this::activeTokenWithDigest)
        .flatMap(
            activeToken ->
                mongoTemplate.findAndModify(
                    activeToken, Update.update(REVOKED, true), RefreshTokenDocument.class))
        .map(session -> new Id(session.userId()))
        .switchIfEmpty(Mono.error(InvalidRefreshTokenException::new));
  }

  @Override
  public Mono<Void> revoke(String refreshToken) {
    return Mono.fromSupplier(() -> refreshTokenGenerator.digest(refreshToken))
        .map(digest -> Query.query(Criteria.where(TOKEN_DIGEST).is(digest)))
        .flatMap(
            byDigest ->
                mongoTemplate.updateFirst(
                    byDigest, Update.update(REVOKED, true), RefreshTokenDocument.class))
        .then();
  }

  @Override
  public Mono<Void> revokeAll(Id userId) {
    return mongoTemplate
        .updateMulti(
            Query.query(Criteria.where("userId").is(userId.value()).and(REVOKED).is(false)),
            Update.update(REVOKED, true),
            RefreshTokenDocument.class)
        .then();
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
                mongoTemplate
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

  private Query activeTokenWithDigest(String digest) {
    return Query.query(
        Criteria.where(TOKEN_DIGEST)
            .is(digest)
            .and(REVOKED)
            .is(false)
            .and("expiresAt")
            .gt(clock.instant()));
  }

  private record IssuedToken(String value, Instant expiresAt) {
    @Override
    public String toString() {
      return "IssuedToken[value=****, expiresAt=" + expiresAt + "]";
    }
  }
}
