package pe.com.peruapps.house_bills_be.domain.exception;

/** The tenant does not exist or belongs to another property (same answer, no leak). */
public class TenantNotFoundException extends DomainException {

  public TenantNotFoundException() {
    super("Tenant not found");
  }
}
