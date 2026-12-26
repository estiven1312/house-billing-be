package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import java.util.concurrent.TimeUnit;
import pe.com.peruapps.house_bills_be.infrastructure.config.MigrationConfig;

/**
 * Refresh tokens: unique digest, lookup by user, deletion once expired. Login attempts: cleanup of
 * idle records (ADR 0001). Index builds cannot run inside a transaction.
 */
@TargetSystem(id = MigrationConfig.DATABASE_TARGET)
@Change(id = "create-security-indexes", author = "house-bills", transactional = false)
public class _0002__CreateSecurityIndexes {

  private static final IndexOptions DELETE_WHEN_EXPIRED =
      new IndexOptions().expireAfter(0L, TimeUnit.SECONDS);

  @Apply
  public void apply(MongoDatabase database) {
    var refreshTokens = database.getCollection("refresh_tokens");
    refreshTokens.createIndex(Indexes.ascending("tokenDigest"), new IndexOptions().unique(true));
    refreshTokens.createIndex(Indexes.ascending("userId"));
    refreshTokens.createIndex(Indexes.ascending("expiresAt"), DELETE_WHEN_EXPIRED);
    database
        .getCollection("login_attempts")
        .createIndex(Indexes.ascending("expiresAt"), DELETE_WHEN_EXPIRED);
  }

  @Rollback
  public void rollback(MongoDatabase database) {
    var refreshTokens = database.getCollection("refresh_tokens");
    refreshTokens.dropIndex(Indexes.ascending("tokenDigest"));
    refreshTokens.dropIndex(Indexes.ascending("userId"));
    refreshTokens.dropIndex(Indexes.ascending("expiresAt"));
    database.getCollection("login_attempts").dropIndex(Indexes.ascending("expiresAt"));
  }
}
