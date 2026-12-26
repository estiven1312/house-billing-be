package pe.com.peruapps.house_bills_be.domain.exception;

/** A bill template, its type or one of its items breaks a rule; the message says which. */
public class InvalidBillException extends DomainException {

  public InvalidBillException(String message) {
    super(message);
  }
}
