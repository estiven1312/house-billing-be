package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.AccountBlockedException;
import pe.com.peruapps.house_bills_be.domain.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.domain.exception.ForbiddenOperationException;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;

class UserTest {

  private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

  private User newUser() {
    return User.createUser(
        "Ana", "Perez", new Email("ana@mail.com"), "ana",
        new PhoneNumber("+51987654321"), "hashed-password", Role.TENANT);
  }

  @Test
  void shouldCreateActiveUserWithoutFailedAttempts() {
    // when
    var user = newUser();

    // then
    assertAll(
        () -> assertEquals(UserStatus.ACTIVE, user.getStatus()),
        () -> assertEquals(0, user.getFailedLoginAttempts()),
        () -> assertNull(user.getLockedUntil()),
        () -> assertEquals("hashed-password", user.getPasswordHash()));
  }

  @Test
  void shouldLockAccountForFifteenMinutesAfterFiveFailedLogins() {
    // given
    var user = newUser();

    // when
    for (int attempt = 0; attempt < User.MAX_FAILED_LOGIN_ATTEMPTS; attempt++) {
      user.registerFailedLogin(NOW);
    }

    // then
    assertAll(
        () -> assertEquals(NOW.plus(User.LOCK_DURATION), user.getLockedUntil()),
        () -> assertTrue(user.isLockedAt(NOW)),
        () -> assertThrows(AccountLockedException.class, () -> user.ensureCanAuthenticate(NOW)));
  }

  @Test
  void shouldNotLockAccountBeforeFiveFailedLogins() {
    // given
    var user = newUser();

    // when
    for (int attempt = 1; attempt < User.MAX_FAILED_LOGIN_ATTEMPTS; attempt++) {
      user.registerFailedLogin(NOW);
    }

    // then
    assertAll(
        () -> assertFalse(user.isLockedAt(NOW)),
        () -> assertDoesNotThrow(() -> user.ensureCanAuthenticate(NOW)));
  }

  @Test
  void shouldAllowAuthenticationOnceLockExpires() {
    // given
    var user = newUser();
    for (int attempt = 0; attempt < User.MAX_FAILED_LOGIN_ATTEMPTS; attempt++) {
      user.registerFailedLogin(NOW);
    }

    // when
    var afterLock = NOW.plus(User.LOCK_DURATION);

    // then
    assertDoesNotThrow(() -> user.ensureCanAuthenticate(afterLock));
  }

  @Test
  void shouldRestartFailedAttemptsCountAfterLockExpires() {
    // given
    var user = newUser();
    for (int attempt = 0; attempt < User.MAX_FAILED_LOGIN_ATTEMPTS; attempt++) {
      user.registerFailedLogin(NOW);
    }

    // when
    user.registerFailedLogin(NOW.plus(User.LOCK_DURATION));

    // then
    assertAll(
        () -> assertEquals(1, user.getFailedLoginAttempts()),
        () -> assertNull(user.getLockedUntil()));
  }

  @Test
  void shouldResetFailedAttemptsOnSuccessfulLogin() {
    // given
    var user = newUser();
    user.registerFailedLogin(NOW);
    user.registerFailedLogin(NOW);

    // when
    user.registerSuccessfulLogin();

    // then
    assertAll(
        () -> assertEquals(0, user.getFailedLoginAttempts()),
        () -> assertNull(user.getLockedUntil()));
  }

  @Test
  void shouldRejectAuthenticationWhenBlocked() {
    // given
    var user = newUser();

    // when
    user.block();

    // then
    assertAll(
        () -> assertEquals(UserStatus.BLOCKED, user.getStatus()),
        () -> assertThrows(AccountBlockedException.class, () -> user.ensureCanAuthenticate(NOW)));
  }

  @Test
  void shouldReactivateAndClearLockWhenUnblocked() {
    // given
    var user = newUser();
    for (int attempt = 0; attempt < User.MAX_FAILED_LOGIN_ATTEMPTS; attempt++) {
      user.registerFailedLogin(NOW);
    }
    user.block();

    // when
    user.unblock();

    // then
    assertAll(
        () -> assertEquals(UserStatus.ACTIVE, user.getStatus()),
        () -> assertEquals(0, user.getFailedLoginAttempts()),
        () -> assertDoesNotThrow(() -> user.ensureCanAuthenticate(NOW)));
  }

  @Test
  void shouldRejectUnblockWhenUserIsNotBlocked() {
    // given
    var user = newUser();

    // when / then
    assertThrows(ForbiddenOperationException.class, user::unblock);
  }

  @Test
  void shouldRejectAuthenticationWhenDisabled() {
    // given
    var user = User.reconstituteUser(
        newUser().getId(), "Ana", "Perez", new Email("ana@mail.com"), "ana",
        new PhoneNumber("+51987654321"), "hashed-password", Role.TENANT,
        UserStatus.DISABLED, 0, null);

    // when / then
    assertThrows(AccountBlockedException.class, () -> user.ensureCanAuthenticate(NOW));
  }
}
