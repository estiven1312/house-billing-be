package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.AccountBlockedException;
import pe.com.peruapps.house_bills_be.domain.exception.ForbiddenOperationException;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;

class UserTest {

  private User newUser() {
    return User.createUser(
        "Ana", "Perez", new Email("ana@mail.com"), "ana",
        new PhoneNumber("+51987654321"), "hashed-password", Role.TENANT);
  }

  @Test
  void shouldCreateActiveUser() {
    // when
    var user = newUser();

    // then
    assertAll(
        () -> assertEquals(UserStatus.ACTIVE, user.getStatus()),
        () -> assertEquals("hashed-password", user.getPasswordHash()),
        () -> assertDoesNotThrow(user::ensureIsActive));
  }

  @Test
  void shouldRejectBlockedUser() {
    // given
    var user = newUser();

    // when
    user.block();

    // then
    assertAll(
        () -> assertEquals(UserStatus.BLOCKED, user.getStatus()),
        () -> assertThrows(AccountBlockedException.class, user::ensureIsActive));
  }

  @Test
  void shouldReactivateWhenUnblocked() {
    // given
    var user = newUser();
    user.block();

    // when
    user.unblock();

    // then
    assertAll(
        () -> assertEquals(UserStatus.ACTIVE, user.getStatus()),
        () -> assertDoesNotThrow(user::ensureIsActive));
  }

  @Test
  void shouldRejectUnblockWhenUserIsNotBlocked() {
    // given
    var user = newUser();

    // when / then
    assertThrows(ForbiddenOperationException.class, user::unblock);
  }

  @Test
  void shouldRejectBlockingAUserThatIsNotActive() {
    // given
    var user = User.reconstituteUser(
        newUser().getId(), "Ana", "Perez", new Email("ana@mail.com"), "ana",
        new PhoneNumber("+51987654321"), "hashed-password", Role.TENANT, UserStatus.DISABLED);

    // when / then
    assertThrows(ForbiddenOperationException.class, user::block);
    assertEquals(UserStatus.DISABLED, user.getStatus());
  }

  @Test
  void shouldRejectDisabledUser() {
    // given
    var user = User.reconstituteUser(
        newUser().getId(), "Ana", "Perez", new Email("ana@mail.com"), "ana",
        new PhoneNumber("+51987654321"), "hashed-password", Role.TENANT, UserStatus.DISABLED);

    // when / then
    assertThrows(AccountBlockedException.class, user::ensureIsActive);
  }
}
