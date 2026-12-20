package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class PropertyPersistenceAdapter implements PropertyPort {

  @Override
  public Mono<Property> save(Property property) {
    return Mono.error(new NotImplementedException("PropertyPort.save"));
  }

  @Override
  public Flux<Property> search(String searchText, Id adminId, Boolean isActive) {
    return Flux.error(new NotImplementedException("PropertyPort.search"));
  }

  @Override
  public Mono<Property> findById(Id id) {
    return Mono.error(new NotImplementedException("PropertyPort.findById"));
  }
}
