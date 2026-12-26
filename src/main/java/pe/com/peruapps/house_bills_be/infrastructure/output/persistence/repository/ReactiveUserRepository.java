package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.UserDocument;
import reactor.core.publisher.Mono;

public interface ReactiveUserRepository extends ReactiveMongoRepository<UserDocument, String> {
  Mono<UserDocument> findByEmail(String email);

  Mono<Boolean> existsByEmail(String email);

  Mono<Boolean> existsByUserName(String userName);

  Mono<UserDocument> findByUserName(String userName);

  Mono<Boolean> existsByRole(String role);
}
