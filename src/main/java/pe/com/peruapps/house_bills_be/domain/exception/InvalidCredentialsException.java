package pe.com.peruapps.house_bills_be.domain.exception;

public class InvalidCredentialsException extends DomainException {

  public InvalidCredentialsException() {
    super("Invalid email or password");
  }
}
