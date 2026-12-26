package pe.com.peruapps.house_bills_be.application.result;

import java.util.List;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.User;

/**
 * The outcome of a registration. {@code initialPassword} exists only here, once: it is never
 * stored in plain text, logged or printed.
 */
public record RegisteredTenant(
    Tenant tenant, User user, String initialPassword, List<OpenPeriod> openPeriodsWithoutTenant) {

  @Override
  public String toString() {
    return "RegisteredTenant[tenantId="
        + tenant.getId().value()
        + ", userName="
        + user.getUserName()
        + ", initialPassword=****]";
  }
}
