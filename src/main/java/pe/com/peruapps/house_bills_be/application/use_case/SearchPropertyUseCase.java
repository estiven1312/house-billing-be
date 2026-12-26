package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.query.SearchPropertyQuery;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import reactor.core.publisher.Flux;

public interface SearchPropertyUseCase {
    Flux<Property> search(SearchPropertyQuery query);
}
