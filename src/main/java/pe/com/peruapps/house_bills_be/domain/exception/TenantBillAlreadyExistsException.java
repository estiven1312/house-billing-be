package pe.com.peruapps.house_bills_be.domain.exception;

public class TenantBillAlreadyExistsException extends DomainException {

  public TenantBillAlreadyExistsException() {
    super("This tenant already has a bill for that billing period");
  }
}
