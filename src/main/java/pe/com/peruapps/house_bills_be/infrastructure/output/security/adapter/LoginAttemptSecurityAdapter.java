package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.application.port.LoginAttemptPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.config.AuthSecurityProperties;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.LoginAttemptDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.repository.ReactiveLoginAttemptRepository;
import reactor.core.publisher.Mono;

/** Counts failed logins in MongoDB and locks a user out using the configured limits. */
@Component
@RequiredArgsConstructor
public class LoginAttemptSecurityAdapter implements LoginAttemptPort {

  private final ReactiveLoginAttemptRepository loginAttemptRepository;
  private final AuthSecurityProperties properties;
  private final Clock clock;

  @Override
  public Mono<Void> ensureNotLocked(Id userId) {
    return loginAttemptRepository
        .findById(userId.value())
        .filter(
            attempts ->
                attempts.lockedUntil() != null && clock.instant().isBefore(attempts.lockedUntil()))
        .flatMap(attempts -> Mono.error(new AccountLockedException(attempts.lockedUntil())))
        .then();
  }

  /** Reaching the limit locks the user and restarts the count. */
  @Override
  public Mono<Void> registerFailure(Id userId) {
    var login = properties.login();
    return incrementOrCreate(userId.value())
        .then(loginAttemptRepository.findById(userId.value()))
        .filter(attempts -> attempts.failedAttempts() >= login.maxFailedAttempts())
        .flatMap(
            attempts ->
                loginAttemptRepository.lockUntil(
                    attempts.userId(), clock.instant().plus(login.lockDuration())))
        .then();
  }

  @Override
  public Mono<Void> reset(Id userId) {
    return loginAttemptRepository.deleteById(userId.value());
  }

  /**
   * Increments atomically; the first failure creates the counter. If a concurrent first failure
   * created it in between, the unique _id rejects the insert and the increment is retried.
   */
  private Mono<Void> incrementOrCreate(String userId) {
    return loginAttemptRepository
        .incrementFailedAttempts(userId)
        .filter(updated -> updated > 0)
        .switchIfEmpty(
            Mono.defer(
                () ->
                    loginAttemptRepository
                        .insert(new LoginAttemptDocument(userId, 1, null))
                        .map(created -> 1L)
                        .onErrorResume(
                            DuplicateKeyException.class,
                            duplicate -> loginAttemptRepository.incrementFailedAttempts(userId))))
        .then();
  }
}
