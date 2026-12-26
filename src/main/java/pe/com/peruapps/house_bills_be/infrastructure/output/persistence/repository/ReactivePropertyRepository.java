package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository;

import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.PropertyDocument;
import reactor.core.publisher.Flux;

public interface ReactivePropertyRepository extends ReactiveMongoRepository<PropertyDocument, String> {

  /**
   * Properties of an admin whose name contains the given pattern, case-insensitive. An empty
   * pattern matches every name. Callers must escape user input (e.g. {@code Pattern.quote}) so it
   * is matched literally and cannot inject regular-expression syntax.
   */
  @Query(
      """
      {
        'adminId': ?1,
        'active': ?2,
        'deletedAt': null,
        'name': { '$regex': ?0, '$options': 'i' }
      }
      """)
  Flux<PropertyDocument> search(String namePattern, String adminId, Boolean active);

  /** Like {@link #search} but also returns soft-deleted properties (history). */
  @Query(
      """
      {
        'adminId': ?1,
        'active': ?2,
        'name': { '$regex': ?0, '$options': 'i' }
      }
      """)
  Flux<PropertyDocument> searchIncludingDeleted(String namePattern, String adminId, Boolean active);
}
