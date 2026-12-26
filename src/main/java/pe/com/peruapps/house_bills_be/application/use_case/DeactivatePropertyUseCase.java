package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

public interface DeactivatePropertyUseCase {
  Mono<Property> execute(Id propertyId);
}
