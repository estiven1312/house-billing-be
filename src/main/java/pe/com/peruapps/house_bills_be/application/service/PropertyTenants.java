package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.TenantAlreadyRegisteredException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.UserNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/** Shared tenant rules of one property: ownership of a tenant and a free document. */
@Component
@RequiredArgsConstructor
public class PropertyTenants {

  private final TenantPort tenantPort;
  private final UserPort userPort;

  /** A tenant of another property gives the same answer as a missing one. */
  public Mono<Tenant> find(Id propertyId, Id tenantId) {
    return tenantPort
        .findById(tenantId)
        .filter(tenant -> propertyId.equals(tenant.getPropertyId()))
        .switchIfEmpty(Mono.error(TenantNotFoundException::new));
  }

  public Mono<TenantDetails> details(Tenant tenant) {
    return userPort
        .findById(tenant.getUserId())
        .switchIfEmpty(Mono.error(UserNotFoundException::new))
        .map(user -> new TenantDetails(tenant, user));
  }

  /** Fails when another active tenant of the property already has this document. */
  public Mono<Void> ensureDocumentIsFree(
      Id propertyId, TypeIdentifierDocument documentType, String documentNumber, Id exceptTenantId) {
    return tenantPort
        .findActiveByPropertyIdAndDocument(propertyId, documentType, documentNumber.strip())
        .filter(tenant -> !tenant.getId().equals(exceptTenantId))
        .hasElements()
        .flatMap(
            taken -> taken ? Mono.error(new TenantAlreadyRegisteredException()) : Mono.empty());
  }
}
