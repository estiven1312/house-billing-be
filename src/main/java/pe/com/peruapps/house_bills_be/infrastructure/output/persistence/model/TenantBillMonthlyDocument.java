package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** A tenant's share of one billing period; (billMonthlyId, tenantId) is unique. */
@Document(collection = "tenant_monthly_bills")
public record TenantBillMonthlyDocument(
    @Id String id,
    String billMonthlyId,
    String tenantId,
    BigDecimal lastMonthMeasure,
    BigDecimal currentMonthMeasure,
    String paymentBillFileId,
    BigDecimal calculatedFee,
    BigDecimal deficitsOrSurpluses,
    BigDecimal finalTotalFee,
    List<Item> feeItems,
    String observation,
    String status,
    String paymentStatus,
    Instant paidAt,
    String previousReadingSource) {

  public record Item(String id, String billMonthlyItemId, BigDecimal feeAmountCharged) {}
}
