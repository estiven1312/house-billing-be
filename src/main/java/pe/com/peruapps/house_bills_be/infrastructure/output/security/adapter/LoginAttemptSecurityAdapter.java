package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.application.port.LoginAttemptPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.config.AuthSecurityProperties;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.LoginAttemptDocument;
import reactor.core.publisher.Mono;

/** Counts failed logins in MongoDB and locks a user out using the configured limits. */
@Component
@RequiredArgsConstructor
public class LoginAttemptSecurityAdapter implements LoginAttemptPort {

  private static final String FAILED_ATTEMPTS = "failedAttempts";
  private static final String LOCKED_UNTIL = "lockedUntil";

  private final ReactiveMongoTemplate mongoTemplate;
  private final AuthSecurityProperties properties;
  private final Clock clock;

  @Override
  public Mono<Void> ensureNotLocked(Id userId) {
    return mongoTemplate
        .findById(userId.value(), LoginAttemptDocument.class)
        .filter(
            attempts ->
                attempts.lockedUntil() != null && clock.instant().isBefore(attempts.lockedUntil()))
        .flatMap(attempts -> Mono.error(new AccountLockedException(attempts.lockedUntil())))
        .then();
  }

  /** Increments atomically; reaching the limit locks the user and restarts the count. */
  @Override
  public Mono<Void> registerFailure(Id userId) {
    var login = properties.login();
    var byUser = Query.query(Criteria.where("_id").is(userId.value()));
    return mongoTemplate
        .findAndModify(
            byUser,
            new Update().inc(FAILED_ATTEMPTS, 1),
            FindAndModifyOptions.options().upsert(true).returnNew(true),
            LoginAttemptDocument.class)
        .filter(attempts -> attempts.failedAttempts() >= login.maxFailedAttempts())
        .flatMap(
            attempts ->
                mongoTemplate.updateFirst(
                    byUser,
                    Update.update(LOCKED_UNTIL, clock.instant().plus(login.lockDuration()))
                        .set(FAILED_ATTEMPTS, 0),
                    LoginAttemptDocument.class))
        .then();
  }

  @Override
  public Mono<Void> reset(Id userId) {
    return mongoTemplate
        .remove(Query.query(Criteria.where("_id").is(userId.value())), LoginAttemptDocument.class)
        .then();
  }
}
