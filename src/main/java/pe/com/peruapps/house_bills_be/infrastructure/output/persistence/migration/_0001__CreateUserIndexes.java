package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import pe.com.peruapps.house_bills_be.infrastructure.config.MigrationConfig;

/** Unique user email. Index builds cannot run inside a transaction, so the change is not one. */
@TargetSystem(id = MigrationConfig.DATABASE_TARGET)
@Change(id = "create-user-indexes", author = "house-bills", transactional = false)
public class _0001__CreateUserIndexes {

  @Apply
  public void apply(MongoDatabase database) {
    database
        .getCollection("users")
        .createIndex(Indexes.ascending("email"), new IndexOptions().unique(true));
  }

  @Rollback
  public void rollback(MongoDatabase database) {
    database.getCollection("users").dropIndex(Indexes.ascending("email"));
  }
}
