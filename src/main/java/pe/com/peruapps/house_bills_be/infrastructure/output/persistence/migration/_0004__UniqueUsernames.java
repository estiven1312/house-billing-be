package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import java.util.ArrayList;
import java.util.HashMap;
import org.bson.Document;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import pe.com.peruapps.house_bills_be.infrastructure.config.MigrationConfig;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration.UsernameBackfill.StoredUser;

/**
 * Backlog feature 24: emails may be shared, usernames are unique and lowercase. Fills in missing
 * or duplicated usernames ({@link UsernameBackfill}), then drops the unique email index and adds a
 * unique username index. Index builds cannot run inside a transaction, so the change is not one;
 * every step can run again safely.
 */
@TargetSystem(id = MigrationConfig.DATABASE_TARGET)
@Change(id = "unique-usernames", author = "house-bills", transactional = false)
public class _0004__UniqueUsernames {

  private static final String USERS = "users";

  @Apply
  public void apply(MongoDatabase database) {
    var users = database.getCollection(USERS);
    var stored = new ArrayList<StoredUser>();
    var storedIds = new HashMap<String, Object>();
    for (Document user : users.find()) {
      String id = String.valueOf(user.get("_id"));
      storedIds.put(id, user.get("_id"));
      stored.add(
          new StoredUser(
              id,
              user.getString("name"),
              user.getString("lastName"),
              user.getString("userName")));
    }
    new UsernameBackfill(new UsernameRules())
        .changes(stored)
        .forEach(
            (id, userName) -> users.updateOne(
                    Filters.eq("_id", storedIds.get(id)), Updates.set("userName", userName)));
    dropIndexIfPresent(database, "email_1");
    users.createIndex(Indexes.ascending("userName"), new IndexOptions().unique(true));
    users.createIndex(Indexes.ascending("email"));
  }

  /** Restores the unique email index; fails if accounts already share an email. */
  @Rollback
  public void rollback(MongoDatabase database) {
    var users = database.getCollection(USERS);
    dropIndexIfPresent(database, "userName_1");
    dropIndexIfPresent(database, "email_1");
    users.createIndex(Indexes.ascending("email"), new IndexOptions().unique(true));
  }

  private void dropIndexIfPresent(MongoDatabase database, String name) {
    var users = database.getCollection(USERS);
    for (Document index : users.listIndexes()) {
      if (name.equals(index.getString("name"))) {
        users.dropIndex(name);
        return;
      }
    }
  }
}
