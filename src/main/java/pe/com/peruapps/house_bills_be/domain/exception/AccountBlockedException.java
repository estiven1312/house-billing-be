package pe.com.peruapps.house_bills_be.domain.exception;

public class AccountBlockedException extends DomainException {

  public AccountBlockedException() {
    super("Account is not active");
  }
}
