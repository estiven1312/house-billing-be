package pe.com.peruapps.house_bills_be.domain.exception;

/** The month range requested for a history download is not valid. */
public class InvalidHistoryRangeException extends DomainException {

  public InvalidHistoryRangeException(String message) {
    super(message);
  }
}
