package pe.com.peruapps.house_bills_be.domain.exception;

/** The property does not exist, or the current user may not see it (same answer, no leak). */
public class PropertyNotFoundException extends DomainException {

  public PropertyNotFoundException() {
    super("Property not found");
  }
}
