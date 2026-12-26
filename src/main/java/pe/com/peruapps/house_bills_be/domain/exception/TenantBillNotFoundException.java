package pe.com.peruapps.house_bills_be.domain.exception;

/** The tenant bill does not exist, or the current user may not see it (same answer, no leak). */
public class TenantBillNotFoundException extends DomainException {

  public TenantBillNotFoundException() {
    super("Tenant bill not found");
  }
}
