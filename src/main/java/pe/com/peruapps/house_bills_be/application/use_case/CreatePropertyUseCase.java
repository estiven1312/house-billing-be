package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.CreateBillCommand;
import pe.com.peruapps.house_bills_be.application.command.CreatePropertyCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import reactor.core.publisher.Mono;

public interface CreatePropertyUseCase {
    Mono<Property> execute(CreatePropertyCommand command);
}
