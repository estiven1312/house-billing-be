package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository;

import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.PropertyEntity;
import reactor.core.publisher.Flux;

public interface ReactivePropertyRepository extends ReactiveMongoRepository<PropertyEntity, String> {

  @Query(
    """
    { 'name'  }
    """)
  Flux<PropertyEntity> findBy(String searchTerm, String adminId, Boolean isActive);
}
