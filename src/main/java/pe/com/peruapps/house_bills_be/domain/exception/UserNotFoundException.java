package pe.com.peruapps.house_bills_be.domain.exception;

public class UserNotFoundException extends DomainException {

  public UserNotFoundException() {
    super("User not found");
  }
}
