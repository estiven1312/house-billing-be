package pe.com.peruapps.house_bills_be.domain.entity;

import java.math.BigDecimal;
import java.util.Objects;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

@Getter
@Setter
public class TeenantBillMonthlyItem {
  private Id id;
  private Id billMonthlyItemId;
  private BigDecimal feeAmountCharged;

  private TeenantBillMonthlyItem(Id id, Id billMonthlyItemId, BigDecimal feeAmountCharged) {
    this.id = Objects.requireNonNull(id, "Id cannot be null");
    this.billMonthlyItemId =
        Objects.requireNonNull(billMonthlyItemId, "billMonthlyItemId must not be null");
    setFeeAmountCharged(feeAmountCharged);
  }

  public void setFeeAmountCharged(BigDecimal feeAmountCharged) {
    if (feeAmountCharged == null) feeAmountCharged = BigDecimal.ZERO;
    if (feeAmountCharged.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("feeAmountCharged must be non-negative");
    }
    this.feeAmountCharged = feeAmountCharged;
  }

  public static TeenantBillMonthlyItem create(Id billMonthlyItemId, BigDecimal feeAmountCharged) {
    return new TeenantBillMonthlyItem(Id.generate(), billMonthlyItemId, feeAmountCharged);
  }

  public static TeenantBillMonthlyItem reconstitute(
      Id id, Id billMonthlyItemId, BigDecimal feeAmountCharged) {
    return new TeenantBillMonthlyItem(id, billMonthlyItemId, feeAmountCharged);
  }
}
