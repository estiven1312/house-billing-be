package pe.com.peruapps.house_bills_be.domain.exception;

public class ForbiddenOperationException extends DomainException {

  public ForbiddenOperationException(String message) {
    super(message);
  }
}
