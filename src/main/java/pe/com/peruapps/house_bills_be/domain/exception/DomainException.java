package pe.com.peruapps.house_bills_be.domain.exception;

/** Base type for business rule violations. */
public abstract class DomainException extends RuntimeException {

  protected DomainException(String message) {
    super(message);
  }
}
