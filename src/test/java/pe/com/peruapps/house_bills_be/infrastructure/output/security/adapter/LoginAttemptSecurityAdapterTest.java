package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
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
  private static final Id USER_ID = new Id("user-1");

  @Mock private ReactiveLoginAttemptRepository loginAttemptRepository;
  private LoginAttemptSecurityAdapter adapter;

  @BeforeEach
  void setUp() {
    var properties =
        new AuthSecurityProperties(null, new AuthSecurityProperties.Login(5, LOCK_DURATION), null);
    adapter =
        new LoginAttemptSecurityAdapter(
            loginAttemptRepository, properties, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void shouldRejectWhileLockIsActive() {
    // given
    var lockedUntil = NOW.plusSeconds(60);
    when(loginAttemptRepository.findById("user-1"))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 0, lockedUntil)));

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
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 0, NOW)));

    // when
    var result = adapter.ensureNotLocked(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
  }

  @Test
  void shouldLockForConfiguredDurationWhenMaximumAttemptsIsReached() {
    // given
    when(loginAttemptRepository.incrementFailedAttempts("user-1")).thenReturn(Mono.just(1L));
    when(loginAttemptRepository.findById("user-1"))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 5, null)));
    when(loginAttemptRepository.lockUntil("user-1", NOW.plus(LOCK_DURATION)))
        .thenReturn(Mono.just(1L));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository).lockUntil("user-1", NOW.plus(LOCK_DURATION));
  }

  @Test
  void shouldNotLockBeforeMaximumAttempts() {
    // given
    when(loginAttemptRepository.incrementFailedAttempts("user-1")).thenReturn(Mono.just(1L));
    when(loginAttemptRepository.findById("user-1"))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 4, null)));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository, never()).lockUntil(any(), any());
  }

  @Test
  void shouldCreateCounterOnFirstFailure() {
    // given
    when(loginAttemptRepository.incrementFailedAttempts("user-1")).thenReturn(Mono.just(0L));
    when(loginAttemptRepository.insert(new LoginAttemptDocument("user-1", 1, null)))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 1, null)));
    when(loginAttemptRepository.findById("user-1"))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 1, null)));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository).insert(new LoginAttemptDocument("user-1", 1, null));
  }

  @Test
  void shouldIncrementWhenAConcurrentFirstFailureCreatedTheCounter() {
    // given
    when(loginAttemptRepository.incrementFailedAttempts("user-1"))
        .thenReturn(Mono.just(0L), Mono.just(1L));
    when(loginAttemptRepository.insert(new LoginAttemptDocument("user-1", 1, null)))
        .thenReturn(Mono.error(new DuplicateKeyException("_id")));
    when(loginAttemptRepository.findById("user-1"))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 2, null)));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(loginAttemptRepository, org.mockito.Mockito.times(2)).incrementFailedAttempts("user-1");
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
