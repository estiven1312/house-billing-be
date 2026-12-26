package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactivePropertyRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class PropertyPersistenceAdapter implements PropertyPort {

  private final ReactivePropertyRepository repository;
  private final PropertyDocumentMapper mapper;

  @Override
  public Mono<Property> save(Property property) {
    return repository.save(mapper.toDocument(property)).map(mapper::toDomain);
  }

  /** The search text is matched literally: regular-expression syntax in it has no effect. */
  @Override
  public Flux<Property> search(
      String searchText, Id adminId, Boolean isActive, boolean includeDeleted) {
    String namePattern = searchText == null || searchText.isEmpty() ? "" : Pattern.quote(searchText);
    var documents =
        includeDeleted
            ? repository.searchIncludingDeleted(namePattern, adminId.value(), isActive)
            : repository.search(namePattern, adminId.value(), isActive);
    return documents.map(mapper::toDomain);
  }

  @Override
  public Mono<Property> findById(Id id) {
    return repository.findById(id.value()).map(mapper::toDomain);
  }
}
