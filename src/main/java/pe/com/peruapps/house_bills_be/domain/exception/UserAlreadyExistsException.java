package pe.com.peruapps.house_bills_be.domain.exception;

public class UserAlreadyExistsException extends DomainException {

  public UserAlreadyExistsException() {
    super("A user with this email already exists");
  }
}
