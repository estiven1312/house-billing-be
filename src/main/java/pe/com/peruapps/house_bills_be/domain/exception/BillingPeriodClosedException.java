package pe.com.peruapps.house_bills_be.domain.exception;

/** The billing period is COMPLETED: nobody, tenant or admin, can change it any more. */
public class BillingPeriodClosedException extends DomainException {

  public BillingPeriodClosedException() {
    super("The billing period is closed");
  }
}
