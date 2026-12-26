package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface TenantPort {
  Flux<Tenant> findByPropertyId(Id propertyId);

  Mono<Tenant> findById(Id tenantId);

  /** Every tenancy of a user: one user can rent in more than one property. */
  Flux<Tenant> findByUserId(Id userId);
}
