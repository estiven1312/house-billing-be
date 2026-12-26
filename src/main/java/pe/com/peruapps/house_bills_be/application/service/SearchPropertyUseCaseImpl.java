package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.query.SearchPropertyQuery;
import pe.com.peruapps.house_bills_be.application.use_case.SearchPropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import reactor.core.publisher.Flux;

@Service
@RequiredArgsConstructor
public class SearchPropertyUseCaseImpl implements SearchPropertyUseCase {
  private final PropertyPort propertyPort;
  private final CurrentUserPort currentUserPort;

  @Override
  public Flux<Property> search(SearchPropertyQuery query) {
    return currentUserPort
        .getFromContext()
        .flatMapMany(u -> propertyPort.search(query.searchText(), u.getId(), query.isActive(), query.includeDeleted()));
  }
}
