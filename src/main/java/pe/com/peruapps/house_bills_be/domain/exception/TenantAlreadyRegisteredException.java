package pe.com.peruapps.house_bills_be.domain.exception;

/** The same document is already an active tenant of the property. */
public class TenantAlreadyRegisteredException extends DomainException {

  public TenantAlreadyRegisteredException() {
    super("This document is already an active tenant of the property");
  }
}
