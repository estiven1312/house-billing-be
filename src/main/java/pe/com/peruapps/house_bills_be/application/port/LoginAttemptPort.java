package pe.com.peruapps.house_bills_be.application.port;

import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * Brute-force protection for logins. A security policy, not a business rule: the maximum number
 * of failed attempts and the lock duration are decided by the infrastructure configuration.
 */
public interface LoginAttemptPort {

  /**
   * Signals {@link pe.com.peruapps.house_bills_be.application.exception.AccountLockedException}
   * while the user is locked out; completes otherwise.
   */
  Mono<Void> ensureNotLocked(Id userId);

  /** Records a failed login; may lock the user out. */
  Mono<Void> registerFailure(Id userId);

  /** Clears the failed logins after a successful login. */
  Mono<Void> reset(Id userId);
}
