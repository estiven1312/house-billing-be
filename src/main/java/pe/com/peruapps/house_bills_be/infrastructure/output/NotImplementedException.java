package pe.com.peruapps.house_bills_be.infrastructure.output;

/** Signals an output adapter operation that has not been implemented yet. */
public class NotImplementedException extends UnsupportedOperationException {

  public NotImplementedException(String operation) {
    super(operation + " is not implemented yet");
  }
}
