package pe.com.peruapps.house_bills_be.domain.exception;

/** A property breaks a business rule; the message says which and is safe to show. */
public class InvalidPropertyException extends DomainException {

  public InvalidPropertyException(String message) {
    super(message);
  }
}
