package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import java.util.List;
import org.bson.Document;
import org.bson.conversions.Bson;
import pe.com.peruapps.house_bills_be.infrastructure.config.MigrationConfig;

/**
 * Backlog feature 22: a document is an active tenant of a property only once. A unique partial
 * index (active tenants only) makes concurrent duplicate registrations fail on save. Existing
 * active duplicates are never changed silently: the change fails and names them, so they can be
 * fixed by hand. Index builds cannot run inside a transaction, and creating the same index again
 * is a no-op, so the change can run again safely.
 */
@TargetSystem(id = MigrationConfig.DATABASE_TARGET)
@Change(id = "unique-active-tenant-document", author = "house-bills", transactional = false)
public class _0005__UniqueActiveTenantDocument {

  private static final String TENANTS = "tenants";
  private static final String INDEX_NAME = "propertyId_1_identifierDocumentType_1_identifierDocumentNumber_1";

  @Apply
  public void apply(MongoDatabase database) {
    var tenants = database.getCollection(TENANTS);
    var duplicate =
        tenants
            .aggregate(
                List.of(
                    Aggregates.match(Filters.eq("active", true)),
                    Aggregates.group(
                        new Document("propertyId", "$propertyId")
                            .append("type", "$identifierDocumentType")
                            .append("number", "$identifierDocumentNumber"),
                        Accumulators.sum("count", 1)),
                    Aggregates.match(Filters.gt("count", 1)),
                    Aggregates.limit(1)))
            .first();
    if (duplicate != null) {
      throw new IllegalStateException(
          "Cannot create the unique active tenant document index: active tenants share a document"
              + " (for example "
              + duplicate.get("_id")
              + "). Deactivate or fix the duplicates and run the change again.");
    }
    tenants.createIndex(indexKeys(), indexOptions());
  }

  @Rollback
  public void rollback(MongoDatabase database) {
    var tenants = database.getCollection(TENANTS);
    for (Document index : tenants.listIndexes()) {
      if (INDEX_NAME.equals(index.getString("name"))) {
        tenants.dropIndex(INDEX_NAME);
        return;
      }
    }
  }

  Bson indexKeys() {
    return Indexes.ascending("propertyId", "identifierDocumentType", "identifierDocumentNumber");
  }

  IndexOptions indexOptions() {
    return new IndexOptions().unique(true).partialFilterExpression(Filters.eq("active", true));
  }
}
