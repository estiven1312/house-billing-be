package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.time.Instant;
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
  private PaymentStatus paymentStatus;
  private Instant paidAt;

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
      String observation,
      PaymentStatus paymentStatus,
      Instant paidAt) {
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
    this.paymentStatus = Objects.requireNonNullElse(paymentStatus, PaymentStatus.NOT_PAYED);
    this.paidAt = paidAt;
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
        null,
        PaymentStatus.NOT_PAYED,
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
      TenantBillStatus status,
      PaymentStatus paymentStatus,
      Instant paidAt) {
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
        observation,
        paymentStatus,
        paidAt);
  }

  public boolean isPaid() {
    return paymentStatus == PaymentStatus.PAYED;
  }

  /**
   * Marks this month as paid by the tenant at {@code paidAt}. The proof is optional: a new proof
   * replaces the linked one, and no proof keeps the one already linked.
   */
  public void markAsPaid(Instant paidAt, String proofFileId) {
    this.paidAt = Objects.requireNonNull(paidAt, "paidAt must not be null");
    this.paymentStatus = PaymentStatus.PAYED;
    if (proofFileId != null) {
      this.paymentBillFileId = proofFileId;
    }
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
