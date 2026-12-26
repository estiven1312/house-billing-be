package pe.com.peruapps.house_bills_be.domain.entity;

import java.util.Locale;
import java.util.Objects;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.AccountBlockedException;
import pe.com.peruapps.house_bills_be.domain.exception.ForbiddenOperationException;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class User {

  @EqualsAndHashCode.Include private final Id id;
  private final String name;
  private final String lastName;
  private final Email email;
  private final String userName;
  private final PhoneNumber phoneNumber;
  private final String passwordHash;
  private final Role role;
  private UserStatus status;

  private User(
      Id id,
      String name,
      String lastName,
      Email email,
      String userName,
      PhoneNumber phoneNumber,
      String passwordHash,
      Role role,
      UserStatus status) {
    this.id = Objects.requireNonNull(id, "Id cannot be null");
    this.name = requireText(name, "Name");
    this.lastName = requireText(lastName, "Last name");
    this.email = Objects.requireNonNull(email, "Email cannot be null");
    this.userName = requireText(userName, "Username").strip().toLowerCase(Locale.ROOT);
    this.phoneNumber = Objects.requireNonNull(phoneNumber, "Phone number cannot be null");
    this.passwordHash = requireText(passwordHash, "Password hash");
    this.role = Objects.requireNonNull(role, "Role cannot be null");
    this.status = Objects.requireNonNull(status, "Status cannot be null");
  }

  /** Creates a new active user. The password must already be hashed. */
  public static User createUser(
      String name,
      String lastName,
      Email email,
      String userName,
      PhoneNumber phoneNumber,
      String passwordHash,
      Role role) {
    return new User(
        Id.generate(), name, lastName, email, userName, phoneNumber, passwordHash, role,
        UserStatus.ACTIVE);
  }

  public static User reconstituteUser(
      Id id,
      String name,
      String lastName,
      Email email,
      String userName,
      PhoneNumber phoneNumber,
      String passwordHash,
      Role role,
      UserStatus status) {
    return new User(
        id, name, lastName, email, userName, phoneNumber, passwordHash, role, status);
  }

  /** Throws when the account is blocked or disabled. */
  public void ensureIsActive() {
    if (status != UserStatus.ACTIVE) {
      throw new AccountBlockedException();
    }
  }

  public void block() {
    if (status != UserStatus.ACTIVE) {
      throw new ForbiddenOperationException("Only active users can be blocked");
    }
    status = UserStatus.BLOCKED;
  }

  public void unblock() {
    if (status != UserStatus.BLOCKED) {
      throw new ForbiddenOperationException("Only blocked users can be unblocked");
    }
    status = UserStatus.ACTIVE;
  }

  private static String requireText(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(field + " cannot be null or blank");
    }
    return value;
  }
}
