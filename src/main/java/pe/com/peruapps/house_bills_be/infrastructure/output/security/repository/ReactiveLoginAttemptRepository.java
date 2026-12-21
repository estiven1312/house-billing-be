package pe.com.peruapps.house_bills_be.infrastructure.output.security.repository;

import java.time.Instant;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.mongodb.repository.Update;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.LoginAttemptDocument;
import reactor.core.publisher.Mono;

public interface ReactiveLoginAttemptRepository
    extends ReactiveMongoRepository<LoginAttemptDocument, String> {

  /** Atomic increment; returns 0 when the user has no counter yet. */
  @Query("{ '_id': ?0 }")
  @Update("{ '$inc': { 'failedAttempts': 1 } }")
  Mono<Long> incrementFailedAttempts(String userId);

  /** Locks the user and restarts the count, so counting starts over once the lock expires. */
  @Query("{ '_id': ?0 }")
  @Update("{ '$set': { 'lockedUntil': ?1, 'failedAttempts': 0 } }")
  Mono<Long> lockUntil(String userId, Instant lockedUntil);
}
