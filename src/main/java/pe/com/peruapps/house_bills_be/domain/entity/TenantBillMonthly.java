package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
public class TenantBillMonthly {
  private Id id;
  private Id billMonthlyId;
  private Id tenantId;
  private BigDecimal lastMonthMeasure;
  private BigDecimal currentMonthMeasure;
  private String paymentBillFileId;
  private BigDecimal calculatedFee;
  private BigDecimal deficitsOrSurpluses;
  private BigDecimal finalTotalFee;
  private List<TenantBillMonthlyItem> feeItems;
  private String observation;
  private TenantBillStatus status;

  private TenantBillMonthly(
      Id id,
      Id billMonthlyId,
      Id tenantId,
      BigDecimal lastMonthMeasure,
      BigDecimal currentMonthMeasure,
      String paymentBillFileId,
      BigDecimal calculatedFee,
      BigDecimal deficitsOrSurpluses,
      BigDecimal finalTotalFee,
      TenantBillStatus status,
      List<TenantBillMonthlyItem> feeItems,
      String observation) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.billMonthlyId = Objects.requireNonNull(billMonthlyId, "billMonthlyId must not be null");
    this.tenantId = Objects.requireNonNull(tenantId, "tenantId must not be null");
    this.lastMonthMeasure = Objects.requireNonNullElse(lastMonthMeasure, BigDecimal.ZERO);
    this.currentMonthMeasure = Objects.requireNonNullElse(currentMonthMeasure, BigDecimal.ZERO);
    this.paymentBillFileId = paymentBillFileId;
    this.calculatedFee = Objects.requireNonNullElse(calculatedFee, BigDecimal.ZERO);
    this.deficitsOrSurpluses = Objects.requireNonNullElse(deficitsOrSurpluses, BigDecimal.ZERO);
    this.finalTotalFee = finalTotalFee;
    this.status = Objects.requireNonNull(status, "tenantBillStatus must not be null");
    this.feeItems = feeItems;
    this.observation = observation;
  }

  public static TenantBillMonthly create(
      Id billMonthlyId,
      Id tenantId,
      BigDecimal lastMonthMeasure,
      BigDecimal currentMonthMeasure,
      String paymentBillFileId,
      BigDecimal calculatedFee,
      BigDecimal deficitsOrSurpluses,
      BigDecimal finalTotalFee,
      List<BillMonthlyItem> feeItems) {
    return new TenantBillMonthly(
        Id.generate(),
        billMonthlyId,
        tenantId,
        lastMonthMeasure,
        currentMonthMeasure,
        paymentBillFileId,
        calculatedFee,
        deficitsOrSurpluses,
        finalTotalFee,
        TenantBillStatus.IN_PROGRESS,
        feeItems.stream()
            .map(item -> TenantBillMonthlyItem.create(item.getBillItemId(), BigDecimal.ZERO))
            .toList(),
        null);
  }

  public static TenantBillMonthly reconstitute(
      Id id,
      Id billMonthlyId,
      Id tenantId,
      BigDecimal lastMonthMeasure,
      BigDecimal currentMonthMeasure,
      String paymentBillFileId,
      BigDecimal calculatedFee,
      BigDecimal deficitsOrSurpluses,
      BigDecimal finalTotalFee,
      List<TenantBillMonthlyItem> feeItems,
      String observation,
      TenantBillStatus status) {
    return new TenantBillMonthly(
        id,
        billMonthlyId,
        tenantId,
        lastMonthMeasure,
        currentMonthMeasure,
        paymentBillFileId,
        calculatedFee,
        deficitsOrSurpluses,
        finalTotalFee,
        status,
        feeItems,
        observation);
  }

  public BigDecimal getLastMonthMeasure() {
    return this.lastMonthMeasure == null ? BigDecimal.ZERO : this.lastMonthMeasure;
  }

  public void registerCurrentMonthMeasure(BigDecimal currentMonthMeasure) {
    if (currentMonthMeasure == null) {
      throw new IllegalArgumentException("currentMonthMeasure must not be null");
    }
    if (currentMonthMeasure.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("currentMonthMeasure must not be negative");
    }
    if (currentMonthMeasure.compareTo(getLastMonthMeasure()) < 0) {
      throw new IllegalArgumentException(
          "currentMonthMeasure must be greater than or equal to lastMonthMeasure");
    }
    this.currentMonthMeasure = currentMonthMeasure;
    this.status = TenantBillStatus.FULFILLED;
  }

  public void modifyFinalTotalFee(BigDecimal finalTotalFee, String observation) {
    Objects.requireNonNull(finalTotalFee, "finalTotalFee must not be null");
    if (finalTotalFee.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("finalTotalFee must not be negative");
    }
    this.finalTotalFee = finalTotalFee;
    this.observation = Objects.requireNonNullElse(observation, "");
  }
}
