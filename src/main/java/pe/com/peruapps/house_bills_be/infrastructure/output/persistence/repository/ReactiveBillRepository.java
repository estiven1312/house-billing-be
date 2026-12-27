package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillDocument;
import reactor.core.publisher.Flux;

public interface ReactiveBillRepository extends ReactiveMongoRepository<BillDocument, String> {

  /** Every template of the property, soft-deleted ones included. */
  Flux<BillDocument> findByPropertyId(String propertyId);

  /** Also matches documents stored before the field existed. */
  Flux<BillDocument> findByPropertyIdAndDeletedAtIsNull(String propertyId);

  Flux<BillDocument> findByDeletedAtIsNull();
}
