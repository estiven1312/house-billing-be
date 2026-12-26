package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import org.bson.conversions.Bson;
import pe.com.peruapps.house_bills_be.infrastructure.config.MigrationConfig;

/**
 * Properties, bills, billing periods, tenants and tenant bills. The two unique indexes stop a bill
 * from getting two periods for one month and a tenant from getting two bills for one period.
 * Index builds cannot run inside a transaction.
 */
@TargetSystem(id = MigrationConfig.DATABASE_TARGET)
@Change(id = "create-billing-indexes", author = "house-bills", transactional = false)
public class _0003__CreateBillingIndexes {

  private static final Bson PROPERTY_ADMIN = Indexes.ascending("adminId", "active");
  private static final Bson BILL_PROPERTY = Indexes.ascending("propertyId");
  private static final Bson PERIOD_OF_BILL = Indexes.ascending("billId", "billingPeriod");
  private static final Bson PERIOD = Indexes.ascending("billingPeriod");
  private static final Bson TENANT_PROPERTY = Indexes.ascending("propertyId");
  private static final Bson TENANT_USER = Indexes.ascending("userId");
  private static final Bson TENANT_BILL_OF_PERIOD = Indexes.ascending("billMonthlyId", "tenantId");
  private static final Bson TENANT_BILL_TENANT = Indexes.ascending("tenantId");

  @Apply
  public void apply(MongoDatabase database) {
    IndexOptions unique = new IndexOptions().unique(true);
    database.getCollection("properties").createIndex(PROPERTY_ADMIN);
    database.getCollection("bills").createIndex(BILL_PROPERTY);
    database.getCollection("monthly_bills").createIndex(PERIOD_OF_BILL, unique);
    database.getCollection("monthly_bills").createIndex(PERIOD);
    database.getCollection("tenants").createIndex(TENANT_PROPERTY);
    database.getCollection("tenants").createIndex(TENANT_USER);
    database.getCollection("tenant_monthly_bills").createIndex(TENANT_BILL_OF_PERIOD, unique);
    database.getCollection("tenant_monthly_bills").createIndex(TENANT_BILL_TENANT);
  }

  @Rollback
  public void rollback(MongoDatabase database) {
    database.getCollection("properties").dropIndex(PROPERTY_ADMIN);
    database.getCollection("bills").dropIndex(BILL_PROPERTY);
    database.getCollection("monthly_bills").dropIndex(PERIOD_OF_BILL);
    database.getCollection("monthly_bills").dropIndex(PERIOD);
    database.getCollection("tenants").dropIndex(TENANT_PROPERTY);
    database.getCollection("tenants").dropIndex(TENANT_USER);
    database.getCollection("tenant_monthly_bills").dropIndex(TENANT_BILL_OF_PERIOD);
    database.getCollection("tenant_monthly_bills").dropIndex(TENANT_BILL_TENANT);
  }
}
