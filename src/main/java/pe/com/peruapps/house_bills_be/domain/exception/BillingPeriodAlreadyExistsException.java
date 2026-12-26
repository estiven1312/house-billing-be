package pe.com.peruapps.house_bills_be.domain.exception;

public class BillingPeriodAlreadyExistsException extends DomainException {

  public BillingPeriodAlreadyExistsException() {
    super("This bill already has a billing period for that month");
  }
}
