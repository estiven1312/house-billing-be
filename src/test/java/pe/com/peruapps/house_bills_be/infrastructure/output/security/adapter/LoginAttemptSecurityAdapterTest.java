package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mongodb.client.result.UpdateResult;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import pe.com.peruapps.house_bills_be.application.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.config.AuthSecurityProperties;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.LoginAttemptDocument;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class LoginAttemptSecurityAdapterTest {

  private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
  private static final Id USER_ID = new Id("user-1");

  @Mock private ReactiveMongoTemplate mongoTemplate;
  private LoginAttemptSecurityAdapter adapter;

  @BeforeEach
  void setUp() {
    var properties =
        new AuthSecurityProperties(
            null, new AuthSecurityProperties.Login(5, Duration.ofMinutes(15)), null);
    adapter =
        new LoginAttemptSecurityAdapter(
            mongoTemplate, properties, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void shouldRejectWhileLockIsActive() {
    // given
    var lockedUntil = NOW.plusSeconds(60);
    when(mongoTemplate.findById("user-1", LoginAttemptDocument.class))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 0, lockedUntil)));

    // when
    var result = adapter.ensureNotLocked(USER_ID);

    // then
    StepVerifier.create(result)
        .expectErrorSatisfies(
            error ->
                assertEquals(lockedUntil, ((AccountLockedException) error).getLockedUntil()))
        .verify();
  }

  @Test
  void shouldAllowOnceLockHasExpired() {
    // given
    when(mongoTemplate.findById("user-1", LoginAttemptDocument.class))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 0, NOW)));

    // when
    var result = adapter.ensureNotLocked(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
  }

  @Test
  void shouldLockForConfiguredDurationWhenMaximumAttemptsIsReached() {
    // given
    when(mongoTemplate.findAndModify(
            any(Query.class), any(Update.class), any(FindAndModifyOptions.class),
            eq(LoginAttemptDocument.class)))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 5, null)));
    when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(LoginAttemptDocument.class)))
        .thenReturn(Mono.just(UpdateResult.acknowledged(1, 1L, null)));
    var update = ArgumentCaptor.forClass(Update.class);

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(mongoTemplate).updateFirst(any(Query.class), update.capture(), eq(LoginAttemptDocument.class));
    var set = update.getValue().getUpdateObject().get("$set", org.bson.Document.class);
    assertEquals(NOW.plus(Duration.ofMinutes(15)), set.get("lockedUntil"));
    assertEquals(0, set.get("failedAttempts"));
  }

  @Test
  void shouldNotLockBeforeMaximumAttempts() {
    // given
    when(mongoTemplate.findAndModify(
            any(Query.class), any(Update.class), any(FindAndModifyOptions.class),
            eq(LoginAttemptDocument.class)))
        .thenReturn(Mono.just(new LoginAttemptDocument("user-1", 4, null)));

    // when
    var result = adapter.registerFailure(USER_ID);

    // then
    StepVerifier.create(result).verifyComplete();
    verify(mongoTemplate, never())
        .updateFirst(any(Query.class), any(Update.class), eq(LoginAttemptDocument.class));
  }
}
