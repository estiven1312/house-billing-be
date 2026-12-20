package pe.com.peruapps.house_bills_be.domain.exception;

import java.time.Instant;
import lombok.Getter;

@Getter
public class AccountLockedException extends DomainException {

  private final Instant lockedUntil;

  public AccountLockedException(Instant lockedUntil) {
    super("Account is temporarily locked due to failed login attempts");
    this.lockedUntil = lockedUntil;
  }
}
