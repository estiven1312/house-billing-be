package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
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

/**
 * Records failed logins in MongoDB and locks a user out after too many failures within the
 * configured window (ADR 0001).
 */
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

  /**
   * Records the failure. Reaching {@code max-failed-attempts} failures within {@code
   * failure-window} locks the user; the same atomic update decides it, so no read is needed.
   */
  @Override
  public Mono<Void> registerFailure(Id userId) {
    var failure = new Failure(userId.value(), clock.instant(), properties.login());
    return recordFailure(failure)
        .filter(matchedRecord -> matchedRecord > 0)
        .switchIfEmpty(Mono.defer(() -> createRecord(failure)))
        .then();
  }

  @Override
  public Mono<Void> reset(Id userId) {
    return loginAttemptRepository.deleteById(userId.value());
  }

  private Mono<Long> recordFailure(Failure failure) {
    return loginAttemptRepository.recordFailure(
        failure.userId(),
        failure.now(),
        failure.windowStart(),
        failure.maxFailedAttempts(),
        failure.lockedUntilIfReached(),
        failure.cleanupAt());
  }

  /**
   * First failure of the user. Two concurrent first failures both try to insert; the unique
   * {@code _id} lets only one succeed, and the other one records its failure on the document that
   * now exists.
   */
  private Mono<Long> createRecord(Failure failure) {
    return loginAttemptRepository
        .insert(failure.firstRecord())
        .thenReturn(1L)
        .onErrorResume(
            DuplicateKeyException.class, createdByConcurrentRequest -> recordFailure(failure));
  }

  /** The values one failed login is recorded with, all derived from the same instant. */
  private record Failure(String userId, Instant now, AuthSecurityProperties.Login login) {

    Instant windowStart() {
      return now.minus(login.failureWindow());
    }

    int maxFailedAttempts() {
      return login.maxFailedAttempts();
    }

    Instant lockedUntilIfReached() {
      return now.plus(login.lockDuration());
    }

    Instant cleanupAt() {
      return now.plus(login.failureWindow());
    }

    LoginAttemptDocument firstRecord() {
      if (maxFailedAttempts() <= 1) {
        var lockedUntil = lockedUntilIfReached();
        return new LoginAttemptDocument(
            userId, List.of(), lockedUntil, Collections.max(List.of(lockedUntil, cleanupAt())));
      }
      return new LoginAttemptDocument(userId, List.of(now), null, cleanupAt());
    }
  }
}
