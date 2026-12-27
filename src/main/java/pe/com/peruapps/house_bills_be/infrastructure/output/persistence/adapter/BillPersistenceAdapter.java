package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveBillRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class BillPersistenceAdapter implements BillPort {

  private final ReactiveBillRepository repository;
  private final BillDocumentMapper mapper;

  @Override
  public Mono<Bill> findById(Id id) {
    return repository.findById(id.value()).map(mapper::toDomain);
  }

  @Override
  public Mono<Bill> save(Bill bill) {
    return repository.save(mapper.toDocument(bill)).map(mapper::toDomain);
  }

  @Override
  public Flux<Bill> searchByPropertyId(Id propertyId, boolean includeDeleted) {
    var documents =
        includeDeleted
            ? repository.findByPropertyId(propertyId.value())
            : repository.findByPropertyIdAndDeletedAtIsNull(propertyId.value());
    return documents.map(mapper::toDomain);
  }

  @Override
  public Flux<Bill> findAllNotDeleted() {
    return repository.findByDeletedAtIsNull().map(mapper::toDomain);
  }
}
