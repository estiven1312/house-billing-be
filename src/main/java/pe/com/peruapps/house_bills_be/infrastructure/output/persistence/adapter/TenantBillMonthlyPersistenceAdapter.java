package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class TenantBillMonthlyPersistenceAdapter implements TenantBillMonthlyPort {

  @Override
  public Mono<TenantBillMonthly> save(TenantBillMonthly tenantBillMonthly) {
    return Mono.error(new NotImplementedException("TenantBillMonthlyPort.save"));
  }

  @Override
  public Mono<TenantBillMonthly> findById(Id id) {
    return Mono.error(new NotImplementedException("TenantBillMonthlyPort.findById"));
  }

  @Override
  public Flux<TenantBillMonthly> findByBillMonthlyId(Id billMonthlyId) {
    return Flux.error(new NotImplementedException("TenantBillMonthlyPort.findByBillMonthlyId"));
  }
}
