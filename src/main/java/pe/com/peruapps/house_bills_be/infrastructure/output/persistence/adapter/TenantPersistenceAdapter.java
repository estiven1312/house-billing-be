package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class TenantPersistenceAdapter implements TenantPort {

  @Override
  public Flux<Tenant> findByPropertyId(Id propertyId) {
    return Flux.error(new NotImplementedException("TenantPort.findByPropertyId"));
  }

  @Override
  public Mono<Tenant> findById(Id tenantId) {
    return Mono.error(new NotImplementedException("TenantPort.findById"));
  }
}
