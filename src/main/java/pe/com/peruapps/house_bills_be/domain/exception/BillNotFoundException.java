package pe.com.peruapps.house_bills_be.domain.exception;

/** The bill does not exist, or the current user may not see it (same answer, no leak). */
public class BillNotFoundException extends DomainException {

  public BillNotFoundException() {
    super("Bill not found");
  }
}
