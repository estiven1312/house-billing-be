package pe.com.peruapps.house_bills_be.domain.entity;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.AccountBlockedException;
import pe.com.peruapps.house_bills_be.domain.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.domain.exception.ForbiddenOperationException;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class User {

  public static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
  public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

  @EqualsAndHashCode.Include private final Id id;
  private final String name;
  private final String lastName;
  private final Email email;
  private final String userName;
  private final PhoneNumber phoneNumber;
  private final String passwordHash;
  private final Role role;
  private UserStatus status;
  private int failedLoginAttempts;
  private Instant lockedUntil;

  private User(
      Id id,
      String name,
      String lastName,
      Email email,
      String userName,
      PhoneNumber phoneNumber,
      String passwordHash,
      Role role,
      UserStatus status,
      int failedLoginAttempts,
      Instant lockedUntil) {
    this.id = Objects.requireNonNull(id, "Id cannot be null");
    this.name = requireText(name, "Name");
    this.lastName = requireText(lastName, "Last name");
    this.email = Objects.requireNonNull(email, "Email cannot be null");
    this.userName = requireText(userName, "Username");
    this.phoneNumber = Objects.requireNonNull(phoneNumber, "Phone number cannot be null");
    this.passwordHash = requireText(passwordHash, "Password hash");
    this.role = Objects.requireNonNull(role, "Role cannot be null");
    this.status = Objects.requireNonNull(status, "Status cannot be null");
    if (failedLoginAttempts < 0) {
      throw new IllegalArgumentException("Failed login attempts cannot be negative");
    }
    this.failedLoginAttempts = failedLoginAttempts;
    this.lockedUntil = lockedUntil;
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
        UserStatus.ACTIVE, 0, null);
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
      UserStatus status,
      int failedLoginAttempts,
      Instant lockedUntil) {
    return new User(
        id, name, lastName, email, userName, phoneNumber, passwordHash, role, status,
        failedLoginAttempts, lockedUntil);
  }

  /** Throws when the account cannot authenticate at the given instant. */
  public void ensureCanAuthenticate(Instant now) {
    if (status != UserStatus.ACTIVE) {
      throw new AccountBlockedException();
    }
    if (isLockedAt(now)) {
      throw new AccountLockedException(lockedUntil);
    }
  }

  public boolean isLockedAt(Instant now) {
    return lockedUntil != null && now.isBefore(lockedUntil);
  }

  /** Counts a failed login; reaching the maximum locks the account for {@link #LOCK_DURATION}. */
  public void registerFailedLogin(Instant now) {
    if (lockedUntil != null && !now.isBefore(lockedUntil)) {
      clearFailedLogins();
    }
    failedLoginAttempts++;
    if (failedLoginAttempts >= MAX_FAILED_LOGIN_ATTEMPTS) {
      lockedUntil = now.plus(LOCK_DURATION);
    }
  }

  public void registerSuccessfulLogin() {
    clearFailedLogins();
  }

  public void block() {
    status = UserStatus.BLOCKED;
  }

  public void unblock() {
    if (status != UserStatus.BLOCKED) {
      throw new ForbiddenOperationException("Only blocked users can be unblocked");
    }
    status = UserStatus.ACTIVE;
    clearFailedLogins();
  }

  private void clearFailedLogins() {
    failedLoginAttempts = 0;
    lockedUntil = null;
  }

  private static String requireText(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(field + " cannot be null or blank");
    }
    return value;
  }
}
