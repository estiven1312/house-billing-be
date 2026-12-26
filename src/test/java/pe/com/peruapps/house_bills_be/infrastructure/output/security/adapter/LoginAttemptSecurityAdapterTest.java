package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import pe.com.peruapps.house_bills_be.application.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.config.AuthSecurityProperties;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.LoginAttemptDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.repository.ReactiveLoginAttemptRepository;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class LoginAttemptSecurityAdapterTest {

  private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
  private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
  private static final Duration FAILURE_WINDOW = Duration.ofMinutes(15);
  private static final Id USER_ID = new Id("user-1");

  @Mock private ReactiveLoginAttemptRepository loginAttemptRepository;
  private LoginAttemptSecurityAdapter adapter;

  @BeforeEach
  void setUp() {
    var properties =
        new AuthSecurityProperties(
            null, new AuthSecurityProperties.Login(5, LOCK_DURATION, FAILURE_WINDOW), null);
    adapter =
        new LoginAttemptSecurityAdapter(
            loginAttemptRepository, properties, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void shouldRejectWhileLockIsActive() {
    // given
    var lockedUntil = NOW.plusSeconds(60);
    when(loginAttemptRepository.findById("user-1"))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", List.of(), lockedUntil, lockedUntil)));

    // when
    var result = adapter.ensureNotLocked(USER_ID);

    // then
    StepVerifier.create(result)
        .expectErrorSatisfies(
            error -> assertEquals(lockedUntil, ((AccountLockedException) error).getLockedUntil()))
        .verify();
  }

  @Test
  void shouldAllowOnceLockHasExpired() {
    // given
    when(loginAttemptRepository.findById("user-1"))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", List.of(), NOW, NOW)));

    // when
    var result = adapter.ensureNotLocked(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
  }

  @Test
  void shouldRecordFailureWithinTheWindowAndLockAtTheLimitInOneUpdate() {
    // given
    when(loginAttemptRepository.recordFailure(
            "user-1", NOW, NOW.minus(FAILURE_WINDOW), 5, NOW.plus(LOCK_DURATION),
            NOW.plus(FAILURE_WINDOW)))
        .thenReturn(Mono.just(1L));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository, never()).insert(any(LoginAttemptDocument.class));
  }

  @Test
  void shouldCreateTheRecordOnFirstFailure() {
    // given
    var firstFailure =
        new LoginAttemptDocument("user-1", List.of(NOW), null, NOW.plus(FAILURE_WINDOW));
    when(loginAttemptRepository.recordFailure(
            "user-1", NOW, NOW.minus(FAILURE_WINDOW), 5, NOW.plus(LOCK_DURATION),
            NOW.plus(FAILURE_WINDOW)))
        .thenReturn(Mono.just(0L));
    when(loginAttemptRepository.insert(firstFailure)).thenReturn(Mono.just(firstFailure));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository).insert(firstFailure);
  }

  @Test
  void shouldLockOnFirstFailureWhenTheLimitIsOne() {
    // given
    var lockedUntil = NOW.plus(LOCK_DURATION);
    var lockedRecord = new LoginAttemptDocument("user-1", List.of(), lockedUntil, lockedUntil);
    adapter =
        new LoginAttemptSecurityAdapter(
            loginAttemptRepository,
            new AuthSecurityProperties(
                null, new AuthSecurityProperties.Login(1, LOCK_DURATION, FAILURE_WINDOW), null),
            Clock.fixed(NOW, ZoneOffset.UTC));
    when(loginAttemptRepository.recordFailure(
            "user-1", NOW, NOW.minus(FAILURE_WINDOW), 1, lockedUntil, NOW.plus(FAILURE_WINDOW)))
        .thenReturn(Mono.just(0L));
    when(loginAttemptRepository.insert(lockedRecord)).thenReturn(Mono.just(lockedRecord));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository).insert(lockedRecord);
  }

  @Test
  void shouldRecordOnTheExistingRecordWhenAConcurrentFirstFailureCreatedIt() {
    // given
    var firstFailure =
        new LoginAttemptDocument("user-1", List.of(NOW), null, NOW.plus(FAILURE_WINDOW));
    when(loginAttemptRepository.recordFailure(
            "user-1", NOW, NOW.minus(FAILURE_WINDOW), 5, NOW.plus(LOCK_DURATION),
            NOW.plus(FAILURE_WINDOW)))
        .thenReturn(Mono.just(0L), Mono.just(1L));
    when(loginAttemptRepository.insert(firstFailure))
        .thenReturn(Mono.error(new DuplicateKeyException("_id")));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository, times(2))
        .recordFailure(
            "user-1", NOW, NOW.minus(FAILURE_WINDOW), 5, NOW.plus(LOCK_DURATION),
            NOW.plus(FAILURE_WINDOW));
  }

  @Test
  void shouldClearCounterOnReset() {
    // given
    when(loginAttemptRepository.deleteById("user-1")).thenReturn(Mono.empty());

    // when
    var result = adapter.reset(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository).deleteById("user-1");
  }
}
