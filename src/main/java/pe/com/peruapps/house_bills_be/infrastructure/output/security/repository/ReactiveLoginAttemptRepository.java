package pe.com.peruapps.house_bills_be.infrastructure.output.security.repository;

import java.time.Instant;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.mongodb.repository.Update;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.LoginAttemptDocument;
import reactor.core.publisher.Mono;

public interface ReactiveLoginAttemptRepository
    extends ReactiveMongoRepository<LoginAttemptDocument, String> {

  /**
   * Records one failure in a single atomic update and returns 0 when the user has no record yet.
   *
   * <ol>
   *   <li>Keeps the failures after {@code windowStart}, adds {@code now}, and keeps only the last
   *       {@code maxFailedAttempts}, so stale or expired-but-not-deleted failures never count.
   *   <li>When {@code maxFailedAttempts} failures remain, sets {@code lockedUntil} and empties the
   *       list, so counting starts over once the lock expires.
   *   <li>Sets {@code expiresAt} to the later of {@code cleanupAt} and {@code lockedUntil}, for the
   *       TTL index only, and drops the old {@code failedAttempts} counter of earlier versions.
   * </ol>
   */
  @Query("{ '_id': ?0 }")
  @Update(
      pipeline = {
        """
        { '$set': { 'failures': { '$slice': [
            { '$concatArrays': [
                { '$filter': {
                    'input': { '$ifNull': [ '$failures', [] ] },
                    'cond': { '$gt': [ '$$this', ?2 ] } } },
                [ ?1 ] ] },
            { '$multiply': [ ?3, -1 ] } ] } } }
        """,
        """
        { '$set': { 'lockedUntil': { '$cond': [
            { '$gte': [ { '$size': '$failures' }, ?3 ] },
            ?4,
            '$lockedUntil' ] } } }
        """,
        """
        { '$set': {
            'failures': { '$cond': [
                { '$gte': [ { '$size': '$failures' }, ?3 ] },
                [],
                '$failures' ] },
            'expiresAt': { '$max': [ ?5, { '$ifNull': [ '$lockedUntil', ?5 ] } ] } } }
        """,
        "{ '$unset': 'failedAttempts' }"
      })
  Mono<Long> recordFailure(
      String userId,
      Instant now,
      Instant windowStart,
      int maxFailedAttempts,
      Instant lockedUntilIfReached,
      Instant cleanupAt);
}
