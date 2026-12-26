package pe.com.peruapps.house_bills_be.infrastructure.output.security;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.LoginAttemptDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.security.model.RefreshTokenDocument;
import reactor.core.publisher.Flux;

/**
 * Unique token digests, lookup by user, automatic deletion of expired refresh tokens, and cleanup
 * of idle login-attempt records.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityIndexInitializer {

  private final ReactiveMongoTemplate mongoTemplate;

  @EventListener(ApplicationReadyEvent.class)
  public void createIndexes() {
    var refreshTokens = mongoTemplate.indexOps(RefreshTokenDocument.class);
    var loginAttempts = mongoTemplate.indexOps(LoginAttemptDocument.class);
    Flux.merge(
            refreshTokens.createIndex(new Index("tokenDigest", Sort.Direction.ASC).unique()),
            refreshTokens.createIndex(new Index("userId", Sort.Direction.ASC)),
            refreshTokens.createIndex(
                new Index("expiresAt", Sort.Direction.ASC).expire(Duration.ZERO)),
            loginAttempts.createIndex(
                new Index("expiresAt", Sort.Direction.ASC).expire(Duration.ZERO)))
        .subscribe(
            index -> log.info("Security index ready: {}", index),
            error -> log.error("Could not create security indexes", error));
  }
}
