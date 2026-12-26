package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.application.use_case.GetTenantUseCase;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/** One tenant of a property of the current admin. */
@Service
@RequiredArgsConstructor
public class GetTenantUseCaseImpl implements GetTenantUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final PropertyTenants propertyTenants;

  @Override
  public Mono<TenantDetails> execute(Id propertyId, Id tenantId) {
    return currentUserPort
        .getFromContext()
        .flatMap(admin -> administeredPropertyFinder.findReadable(propertyId, admin.getId()))
        .flatMap(property -> propertyTenants.find(property.getId(), tenantId))
        .flatMap(propertyTenants::details);
  }
}
