package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * The billing period of a bill for one month. {@code billingPeriod} is stored as "yyyy-MM", which
 * sorts in month order; (billId, billingPeriod) is unique.
 */
@Document(collection = "monthly_bills")
public record BillMonthlyDocument(
    @Id String id,
    String billId,
    String billingPeriod,
    String name,
    List<Item> items,
    BigDecimal consumptionInBill,
    BigDecimal chargeInBill,
    BigDecimal totalConsumption,
    BigDecimal totalCharge,
    String billStatus,
    String paymentStatus,
    String billFileId,
    String paymentFileId) {

  public record Item(String billItemId, String chargeType, String feeMode, BigDecimal feeAmount) {}
}
