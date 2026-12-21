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
    return countFailure(userId.value())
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
   * Adds one failed attempt. MongoDB's {@code $inc} is atomic, so concurrent failures are never
   * lost. When the user has no counter yet, the update matches nothing and the counter is created.
   */
  private Mono<Void> countFailure(String userId) {
    return loginAttemptRepository
        .incrementFailedAttempts(userId)
        .filter(matchedCounter -> matchedCounter > 0)
        .switchIfEmpty(Mono.defer(() -> createCounter(userId)))
        .then();
  }

  /**
   * First failure of the user. Two concurrent first failures both try to insert; the unique
   * {@code _id} lets only one succeed, and the other one simply counts its attempt on the counter
   * that now exists.
   */
  private Mono<Long> createCounter(String userId) {
    return loginAttemptRepository
        .insert(new LoginAttemptDocument(userId, 1, null))
        .thenReturn(1L)
        .onErrorResume(
            DuplicateKeyException.class,
            createdByConcurrentRequest -> loginAttemptRepository.incrementFailedAttempts(userId));
  }
}
