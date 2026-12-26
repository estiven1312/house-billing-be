package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class BillPersistenceAdapter implements BillPort {

  @Override
  public Mono<Bill> findById(Id id) {
    return Mono.error(new NotImplementedException("BillPort.findById"));
  }

  @Override
  public Mono<Bill> save(Bill bill) {
    return Mono.error(new NotImplementedException("BillPort.save"));
  }

  @Override
  public Mono<Void> deleteById(Id id) {
    return Mono.error(new NotImplementedException("BillPort.deleteById"));
  }

  @Override
  public Flux<Bill> searchByPropertyId(Id propertyId) {
    return Flux.error(new NotImplementedException("BillPort.searchByPropertyId"));
  }

  @Override
  public Flux<Bill> findAll() {
    return Flux.error(new NotImplementedException("BillPort.findAll"));
  }
}
