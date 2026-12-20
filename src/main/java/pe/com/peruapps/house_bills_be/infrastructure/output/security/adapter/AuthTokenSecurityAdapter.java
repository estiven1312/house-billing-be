package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.time.Clock;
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

  private final JwtEncoder jwtEncoder;
  private final ReactiveMongoTemplate mongoTemplate;
  private final RefreshTokenGenerator refreshTokenGenerator;
  private final AuthSecurityProperties properties;
  private final Clock clock;

  @Override
  public Mono<AuthTokens> issue(User user) {
    return Mono.defer(
        () -> {
          var now = clock.instant();
          var jwt = properties.jwt();
          var accessTokenExpiresAt = now.plus(jwt.accessTokenValidity());
          var claims =
              JwtClaimsSet.builder()
                  .issuer(jwt.issuer())
                  .subject(user.getId().value())
                  .issuedAt(now)
                  .expiresAt(accessTokenExpiresAt)
                  .claim(SecurityConfig.ROLE_CLAIM, user.getRole().name())
                  .build();
          var accessToken =
              jwtEncoder
                  .encode(
                      JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                  .getTokenValue();
          var refreshToken = refreshTokenGenerator.generate();
          var session =
              new RefreshTokenDocument(
                  UUID.randomUUID().toString(),
                  user.getId().value(),
                  refreshTokenGenerator.digest(refreshToken),
                  now.plus(jwt.refreshTokenValidity()),
                  false);
          return mongoTemplate
              .insert(session)
              .map(
                  saved ->
                      new AuthTokens(
                          accessToken, accessTokenExpiresAt, refreshToken, saved.expiresAt()));
        });
  }

  /** Atomically revokes an active token, so a refresh token can be used only once. */
  @Override
  public Mono<Id> consume(String refreshToken) {
    return Mono.defer(
        () -> {
          var activeToken =
              Query.query(
                  Criteria.where(TOKEN_DIGEST)
                      .is(refreshTokenGenerator.digest(refreshToken))
                      .and(REVOKED)
                      .is(false)
                      .and("expiresAt")
                      .gt(clock.instant()));
          return mongoTemplate
              .findAndModify(activeToken, Update.update(REVOKED, true), RefreshTokenDocument.class)
              .map(session -> new Id(session.userId()))
              .switchIfEmpty(Mono.error(InvalidRefreshTokenException::new));
        });
  }

  @Override
  public Mono<Void> revoke(String refreshToken) {
    return Mono.defer(
            () ->
                mongoTemplate.updateFirst(
                    Query.query(
                        Criteria.where(TOKEN_DIGEST).is(refreshTokenGenerator.digest(refreshToken))),
                    Update.update(REVOKED, true),
                    RefreshTokenDocument.class))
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
}
