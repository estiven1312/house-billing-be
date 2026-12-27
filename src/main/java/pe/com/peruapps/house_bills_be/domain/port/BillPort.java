package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface BillPort {
    /** The template with that id, also when it is soft-deleted. */
    Mono<Bill> findById(Id id);
    Mono<Bill> save(Bill bill);

    /** The property's templates; soft-deleted ones only when {@code includeDeleted}. */
    Flux<Bill> searchByPropertyId(Id propertyId, boolean includeDeleted);

    /** The templates of every property that are not soft-deleted. */
    Flux<Bill> findAllNotDeleted();
}
