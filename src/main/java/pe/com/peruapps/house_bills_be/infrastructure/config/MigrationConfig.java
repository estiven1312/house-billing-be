package pe.com.peruapps.house_bills_be.infrastructure.config;

import com.mongodb.client.MongoClient;
import io.flamingock.store.mongodb.sync.MongoDBSyncAuditStore;
import io.flamingock.targetsystem.mongodb.sync.MongoDBSyncTargetSystem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Flamingock runs the versioned changes in {@code infrastructure.output.persistence.migration} once
 * each, at startup, before the application is ready. Its audit log and lock live in the same
 * database ({@code flamingockAuditLog}, {@code flamingockLock}).
 */
@Configuration
public class MigrationConfig {

  public static final String DATABASE_TARGET = "house-bills-db";

  @Bean
  public MongoDBSyncTargetSystem houseBillsDatabase(
      MongoClient mongoClient, @Value("${spring.mongodb.database}") String databaseName) {
    return new MongoDBSyncTargetSystem(DATABASE_TARGET, mongoClient, databaseName);
  }

  @Bean
  public MongoDBSyncAuditStore migrationAuditStore(MongoDBSyncTargetSystem houseBillsDatabase) {
    return MongoDBSyncAuditStore.from(houseBillsDatabase);
  }
}
