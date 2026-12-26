package pe.com.peruapps.house_bills_be.infrastructure.output.security.repository;

import java.time.Instant;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.mongodb.repository.Update;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.RefreshTokenDocument;
import reactor.core.publisher.Mono;

public interface ReactiveRefreshTokenRepository
    extends ReactiveMongoRepository<RefreshTokenDocument, String> {

  Mono<RefreshTokenDocument> findByTokenDigest(String tokenDigest);

  /** Finds the token only while it is neither revoked nor expired. */
  @Query("{ 'tokenDigest': ?0, 'revoked': false, 'expiresAt': { '$gt': ?1 } }")
  Mono<RefreshTokenDocument> findActiveByTokenDigest(String tokenDigest, Instant now);

  /**
   * Revokes the token only while it is still active, in a single atomic update. Returns 1 for
   * the one caller that wins, 0 when it was already used, revoked or expired.
   */
  @Query("{ 'tokenDigest': ?0, 'revoked': false, 'expiresAt': { '$gt': ?1 } }")
  @Update("{ '$set': { 'revoked': true } }")
  Mono<Long> revokeIfActive(String tokenDigest, Instant now);

  @Query("{ 'tokenDigest': ?0 }")
  @Update("{ '$set': { 'revoked': true } }")
  Mono<Long> revokeByTokenDigest(String tokenDigest);

  @Query("{ 'userId': ?0, 'revoked': false }")
  @Update("{ '$set': { 'revoked': true } }")
  Mono<Long> revokeAllByUserId(String userId);
}
