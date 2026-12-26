package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.UpdatePropertyCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import reactor.core.publisher.Mono;

public interface UpdatePropertyUseCase {
  Mono<Property> execute(UpdatePropertyCommand command);
}
