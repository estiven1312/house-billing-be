package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveTenantBillMonthlyRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class TenantBillMonthlyPersistenceAdapter implements TenantBillMonthlyPort {

  private final ReactiveTenantBillMonthlyRepository repository;
  private final TenantBillMonthlyDocumentMapper mapper;

  /** The unique (billMonthlyId, tenantId) index turns a second bill of the same tenant into an error. */
  @Override
  public Mono<TenantBillMonthly> save(TenantBillMonthly tenantBillMonthly) {
    return repository
        .save(mapper.toDocument(tenantBillMonthly))
        .map(mapper::toDomain)
        .onErrorMap(DuplicateKeyException.class, _ -> new TenantBillAlreadyExistsException());
  }

  @Override
  public Mono<TenantBillMonthly> findById(Id id) {
    return repository.findById(id.value()).map(mapper::toDomain);
  }

  @Override
  public Flux<TenantBillMonthly> findByBillMonthlyId(Id billMonthlyId) {
    return repository.findByBillMonthlyId(billMonthlyId.value()).map(mapper::toDomain);
  }

  @Override
  public Flux<TenantBillMonthly> findByTenantId(Id tenantId) {
    return repository.findByTenantId(tenantId.value()).map(mapper::toDomain);
  }
}
