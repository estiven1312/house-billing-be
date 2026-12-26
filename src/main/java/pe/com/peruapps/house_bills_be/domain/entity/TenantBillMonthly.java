package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PreviousReadingSource;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidReadingException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
public class TenantBillMonthly {
  private Id id;
  private Id billMonthlyId;
  private Id tenantId;
  private BigDecimal lastMonthMeasure;
  private PreviousReadingSource previousReadingSource;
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
      Instant paidAt,
      PreviousReadingSource previousReadingSource) {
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
    this.previousReadingSource =
        Objects.requireNonNullElse(previousReadingSource, PreviousReadingSource.PREVIOUS_PERIOD);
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
        null,
        PreviousReadingSource.PREVIOUS_PERIOD);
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
      Instant paidAt,
      PreviousReadingSource previousReadingSource) {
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
        paidAt,
        previousReadingSource);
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

  /** Saves the tenant's current reading; it must be non-negative and not below the previous one. */
  /** One fee item per item of the period, not charged yet; the split fills the amounts. */
  public void replaceFeeItems(List<BillMonthlyItem> periodItems) {
    Objects.requireNonNull(periodItems, "periodItems must not be null");
    this.feeItems =
        new ArrayList<>(
            periodItems.stream()
                .map(item -> TenantBillMonthlyItem.create(item.getBillItemId(), BigDecimal.ZERO))
                .toList());
  }

  public void registerCurrentMonthMeasure(BigDecimal currentMonthMeasure) {
    if (currentMonthMeasure == null) {
      throw new InvalidReadingException("The reading is required");
    }
    if (currentMonthMeasure.signum() < 0) {
      throw new InvalidReadingException("The reading cannot be negative");
    }
    if (currentMonthMeasure.compareTo(getLastMonthMeasure()) < 0) {
      throw new InvalidReadingException(
          "The reading cannot be lower than the previous reading ("
              + getLastMonthMeasure().toPlainString()
              + ")");
    }
    this.currentMonthMeasure = currentMonthMeasure;
    this.status = TenantBillStatus.FULFILLED;
  }

  /**
   * Follows the previous period's closing reading when this bill's previous reading was copied
   * from it; opening and manual previous readings are never overwritten. Returns whether it changed.
   */
  public boolean followPreviousPeriodReading(BigDecimal closingReading) {
    Objects.requireNonNull(closingReading, "closingReading must not be null");
    if (previousReadingSource != PreviousReadingSource.PREVIOUS_PERIOD
        || closingReading.compareTo(getLastMonthMeasure()) == 0) {
      return false;
    }
    this.lastMonthMeasure = closingReading;
    return true;
  }

  /** The previous reading is this period's opening reading, so it never follows another period. */
  public void markPreviousReadingAsOpening() {
    this.previousReadingSource = PreviousReadingSource.OPENING;
  }

  /** A reading was sent but the previous reading followed later is higher; blocks the split. */
  public boolean isReadingInconsistent() {
    return status == TenantBillStatus.FULFILLED
        && getCurrentMonthMeasure().compareTo(getLastMonthMeasure()) < 0;
  }

  public BigDecimal getConsumption() {
    return getCurrentMonthMeasure().subtract(getLastMonthMeasure());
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
