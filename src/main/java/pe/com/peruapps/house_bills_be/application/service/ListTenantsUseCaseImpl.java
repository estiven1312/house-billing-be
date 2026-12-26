package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.application.use_case.ListTenantsUseCase;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;

/** The tenants of a property of the current admin, inactive ones included. */
@Service
@RequiredArgsConstructor
public class ListTenantsUseCaseImpl implements ListTenantsUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final TenantPort tenantPort;
  private final PropertyTenants propertyTenants;

  @Override
  public Flux<TenantDetails> execute(Id propertyId) {
    return currentUserPort
        .getFromContext()
        .flatMap(admin -> administeredPropertyFinder.findReadable(propertyId, admin.getId()))
        .flatMapMany(property -> tenantPort.findByPropertyId(property.getId()))
        .concatMap(propertyTenants::details);
  }
}
