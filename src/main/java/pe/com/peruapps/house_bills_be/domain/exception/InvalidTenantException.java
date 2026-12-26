package pe.com.peruapps.house_bills_be.domain.exception;

/** A tenant breaks a business rule; the message says which and is safe to show. */
public class InvalidTenantException extends DomainException {

  public InvalidTenantException(String message) {
    super(message);
  }
}
