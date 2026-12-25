package pe.com.peruapps.house_bills_be.application.port;

import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * Session tokens of authenticated users. A technical concern of the application, not of the
 * domain: how tokens are signed and stored is decided by the infrastructure.
 */
public interface AuthTokenPort {

  /** Issues an access token and a new refresh token for the user. */
  Mono<AuthTokens> issue(User user);

  /**
   * Returns the user id of an active refresh token without using it up. Signals {@link
   * pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException} when it is
   * unknown, expired or revoked.
   */
  Mono<Id> resolve(String refreshToken);

  /**
   * Validates and revokes a refresh token (rotation) and returns its user id. Signals {@link
   * pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException} when it is
   * unknown, expired or revoked.
   */
  Mono<Id> consume(String refreshToken);

  /** Revokes one refresh token; completes silently when it is unknown. */
  Mono<Void> revoke(String refreshToken);

  /** Revokes every refresh token of the user. */
  Mono<Void> revokeAll(Id userId);
}
