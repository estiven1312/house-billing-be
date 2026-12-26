package pe.com.peruapps.house_bills_be.application.result;

import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.User;

/** A tenant with the account it logs in with. */
public record TenantDetails(Tenant tenant, User user) {}
