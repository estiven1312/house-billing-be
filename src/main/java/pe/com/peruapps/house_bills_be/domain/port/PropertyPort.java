package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PropertyPort {
  Mono<Property> save(Property property);

  /** The admin's properties; soft-deleted ones only when {@code includeDeleted}. */
  Flux<Property> search(String searchText, Id adminId, Boolean isActive, boolean includeDeleted);

  Mono<Property> findById(Id id);
}
