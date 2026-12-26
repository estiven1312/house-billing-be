package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface BillPort {
    Mono<Bill> findById(Id id);
    Mono<Bill> save(Bill bill);
    Mono<Void> deleteById(Id id);
    Flux<Bill> searchByPropertyId(Id propertyId);
    Flux<Bill> findAll();
}
