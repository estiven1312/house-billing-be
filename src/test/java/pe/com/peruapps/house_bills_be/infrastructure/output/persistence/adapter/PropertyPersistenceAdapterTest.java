package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.PropertyDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactivePropertyRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class PropertyPersistenceAdapterTest {

  @Mock private ReactivePropertyRepository repository;

  private final PropertyDocumentMapper mapper = new PropertyDocumentMapper();

  private PropertyPersistenceAdapter adapter() {
    return new PropertyPersistenceAdapter(repository, mapper);
  }

  private PropertyDocument document() {
    return new PropertyDocument("property-1", "Tower", "Main St 1", "desc", true, "admin-1", null, null, null);
  }

  @Test
  void searchMatchesTheTextLiterally() {
    // given
    when(repository.search(Pattern.quote("a.*b"), "admin-1", true)).thenReturn(Flux.just(document()));

    // when / then
    StepVerifier.create(adapter().search("a.*b", new Id("admin-1"), true, false))
        .expectNextMatches(property -> property.getId().equals(new Id("property-1")))
        .verifyComplete();
  }

  @Test
  void searchWithoutTextMatchesEveryName() {
    // given
    when(repository.search("", "admin-1", true)).thenReturn(Flux.empty());

    // when / then
    StepVerifier.create(adapter().search(null, new Id("admin-1"), true, false)).verifyComplete();
    verify(repository).search("", "admin-1", true);
  }

  @Test
  void searchIncludingDeletedUsesTheQueryWithoutTheDeletionFilter() {
    // given
    when(repository.searchIncludingDeleted("", "admin-1", true)).thenReturn(Flux.just(document()));

    // when / then
    StepVerifier.create(adapter().search("", new Id("admin-1"), true, true)).expectNextCount(1).verifyComplete();
  }

  @Test
  void saveStoresAndReturnsTheProperty() {
    // given
    var property = Property.create("Tower", "Main St 1", "desc", new Id("admin-1"), null);
    when(repository.save(any(PropertyDocument.class)))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    // when / then
    StepVerifier.create(adapter().save(property))
        .expectNextMatches(saved -> saved.getId().equals(property.getId()))
        .verifyComplete();
  }

  @Test
  void findByIdReturnsEmptyWhenMissing() {
    // given
    when(repository.findById("missing")).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(adapter().findById(new Id("missing"))).verifyComplete();
  }
}
