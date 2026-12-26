package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.TenantDocument;
import reactor.core.publisher.Flux;

public interface ReactiveTenantRepository extends ReactiveMongoRepository<TenantDocument, String> {

  Flux<TenantDocument> findByPropertyId(String propertyId);

  Flux<TenantDocument> findByUserId(String userId);

  Flux<TenantDocument> findByPropertyIdAndActiveAndIdentifierDocumentTypeAndIdentifierDocumentNumber(
      String propertyId, boolean active, String identifierDocumentType, String identifierDocumentNumber);
}
