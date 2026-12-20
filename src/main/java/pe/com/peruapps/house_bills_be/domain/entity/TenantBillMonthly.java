package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
public class TeenantBillMonthly {
  private Id id;
  private Id billMonthlyId;
  private Id tenantId;
  private BigDecimal lastMonthMeasure;
  private BigDecimal currentMonthMeasure;
  private String paymentBillFileId;
  private BigDecimal calculatedFee;
  private BigDecimal deficitsOrSurpluses;
  private BigDecimal finalTotalFee;
  private List<TeenantBillMonthlyItem> feeItems;

  private TeenantBillMonthly(
      Id id,
      Id billMonthlyId,
      Id tenantId,
      BigDecimal lastMonthMeasure,
      BigDecimal currentMonthMeasure,
      String paymentBillFileId,
      BigDecimal calculatedFee,
      BigDecimal deficitsOrSurpluses,
      BigDecimal finalTotalFee,
      List<TeenantBillMonthlyItem> feeItems) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.billMonthlyId = Objects.requireNonNull(billMonthlyId, "billMonthlyId must not be null");
    this.tenantId = Objects.requireNonNull(tenantId, "tenantId must not be null");
    this.lastMonthMeasure = Objects.requireNonNullElse(lastMonthMeasure, BigDecimal.ZERO);
    this.currentMonthMeasure = Objects.requireNonNullElse(currentMonthMeasure, BigDecimal.ZERO);
    if(currentMonthMeasure.compareTo(lastMonthMeasure) < 0) {
      throw new IllegalArgumentException("currentMonthMeasure must be greater than or equal to lastMonthMeasure");
    }
    this.paymentBillFileId = paymentBillFileId;
    this.calculatedFee = Objects.requireNonNullElse(calculatedFee, BigDecimal.ZERO);
    this.deficitsOrSurpluses = Objects.requireNonNullElse(deficitsOrSurpluses, BigDecimal.ZERO);
    this.finalTotalFee = finalTotalFee;
    this.feeItems = feeItems;
  }

  public static TeenantBillMonthly create(
      Id billMonthlyId,
      Id tenantId,
      BigDecimal lastMonthMeasure,
      BigDecimal currentMonthMeasure,
      String paymentBillFileId,
      BigDecimal calculatedFee,
      BigDecimal deficitsOrSurpluses,
      BigDecimal finalTotalFee,
      List<BillMonthlyItem> feeItems) {
    return new TeenantBillMonthly(
        Id.generate(),
        billMonthlyId,
        tenantId,
        lastMonthMeasure,
        currentMonthMeasure,
        paymentBillFileId,
        calculatedFee,
        deficitsOrSurpluses,
        finalTotalFee,
        feeItems.stream()
            .map(item -> TeenantBillMonthlyItem.create(item.getBillItemId(), BigDecimal.ZERO))
            .toList());
  }

  public BigDecimal getLastMonthMeasure() {
    return this.lastMonthMeasure == null ? BigDecimal.ZERO : this.lastMonthMeasure;
  }
}
