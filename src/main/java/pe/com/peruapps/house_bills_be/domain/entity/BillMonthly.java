package pe.com.peruapps.house_bills_be.domain.entity;

import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodClosedException;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Getter
@EqualsAndHashCode
public class BillMonthly {

  private final Id id;
  private final Id billId;
  private final YearMonth billingPeriod;
  private final String name;
  private List<BillMonthlyItem> itemsToCharge;

  /**
   * Represents the consumption and charge for the current bill, which may differ from the total
   * consumption and charge due to adjustments, deficits caused by the way that companies measure
   * the consumption, or any other reason that may cause the consumption and charge of the current
   * bill.
   */
  private BigDecimal consumptionInBill;

  private BigDecimal chargeInBill;

  /** Represents the consumption and charge calculated by adding every TeenantBillMonthlyDeclared */
  private BigDecimal totalConsumption;

  private BigDecimal totalCharge;

  private BillStatus billStatus;
  private PaymentStatus paymentStatus;

  private String billFileId;
  private String paymentFileId;

  private BillMonthly(
      Id id,
      Bill bill,
      YearMonth billingPeriod,
      String name,
      List<BillMonthlyItem> itemsToCharge,
      BigDecimal consumptionInBill,
      BigDecimal chargeInBill,
      BigDecimal totalConsumption,
      BigDecimal totalCharge,
      BillStatus billStatus,
      PaymentStatus paymentStatus,
      String billFileId,
      String paymentFileId) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.billId = Objects.requireNonNull(bill.getId(), "billId must not be null");
    this.billingPeriod = Objects.requireNonNull(billingPeriod, "billingPeriod must not be null");
    this.name =
        Objects.requireNonNullElse(
            name,
            "Bill %s - %s - %d"
                .formatted(
                    bill.getType().label(),
                    this.billingPeriod.getMonth().name(),
                    this.billingPeriod.getYear()));
    if (itemsToCharge == null || itemsToCharge.isEmpty()) {
      throw new IllegalArgumentException("itemsToCharge must not be null or empty");
    }
    this.itemsToCharge = itemsToCharge;
    this.consumptionInBill = Objects.requireNonNullElse(consumptionInBill, BigDecimal.ZERO);
    this.chargeInBill = Objects.requireNonNullElse(chargeInBill, BigDecimal.ZERO);
    this.totalConsumption = Objects.requireNonNullElse(totalConsumption, BigDecimal.ZERO);
    this.totalCharge = Objects.requireNonNullElse(totalCharge, BigDecimal.ZERO);
    this.billStatus = Objects.requireNonNull(billStatus, "Status cannot be null");
    this.paymentStatus = Objects.requireNonNull(paymentStatus, "Payment status cannot be null");
    this.billFileId = billFileId;
    this.paymentFileId = paymentFileId;
  }

  private BillMonthly(
      Id id,
      Id billId,
      YearMonth billingPeriod,
      String name,
      List<BillMonthlyItem> itemsToCharge,
      BigDecimal consumptionInBill,
      BigDecimal chargeInBill,
      BigDecimal totalConsumption,
      BigDecimal totalCharge,
      BillStatus billStatus,
      PaymentStatus paymentStatus,
      String billFileId,
      String paymentFileId) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.billId = Objects.requireNonNull(billId, "billId must not be null");
    this.billingPeriod = Objects.requireNonNull(billingPeriod, "billingPeriod must not be null");
    this.name = name;
    if (itemsToCharge == null || itemsToCharge.isEmpty()) {
      throw new IllegalArgumentException("itemsToCharge must not be null or empty");
    }
    this.itemsToCharge = itemsToCharge;
    this.consumptionInBill = Objects.requireNonNullElse(consumptionInBill, BigDecimal.ZERO);
    this.chargeInBill = Objects.requireNonNullElse(chargeInBill, BigDecimal.ZERO);
    this.totalConsumption = Objects.requireNonNullElse(totalConsumption, BigDecimal.ZERO);
    this.totalCharge = Objects.requireNonNullElse(totalCharge, BigDecimal.ZERO);
    this.billStatus = Objects.requireNonNullElse(billStatus, BillStatus.IN_PROGRESS);
    this.paymentStatus = Objects.requireNonNullElse(paymentStatus, PaymentStatus.NOT_PAYED);
    this.billFileId = billFileId;
    this.paymentFileId = paymentFileId;
  }

  public void setPaymentFileId(String fileId) {
    Objects.requireNonNull(fileId);
    if (fileId.isEmpty()) throw new IllegalArgumentException("fileId must not be empty");
    this.paymentFileId = fileId;
    this.paymentStatus = PaymentStatus.PAYED;
  }

  public void updateBillFileId(String billFileId) {
    this.billFileId = Objects.requireNonNull(billFileId, "billFileId must not be null");
  }

  public void setConsumptionInBill(BigDecimal chargeInBill, BigDecimal consumptionInBill) {
    if (this.billStatus == BillStatus.COMPLETED)
      throw new IllegalStateException(
          "Bill status must not be COMPLETED to set consumption and charge in bill");
    Objects.requireNonNull(consumptionInBill, "consumptionInBill must not be null");
    Objects.requireNonNull(chargeInBill, "chargeInBill must not be null");
    if (consumptionInBill.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("consumptionInBill must not be below ZERO (0)");
    if (chargeInBill.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("chargeInBill must not be below ZERO (0)");
    this.consumptionInBill = consumptionInBill;
    this.chargeInBill = chargeInBill;
    this.billStatus = BillStatus.FULFILLED;
  }

  public void calculateConsumptionAndCharge(BigDecimal totalConsumption, BigDecimal totalCharge) {
    if (this.billStatus == BillStatus.COMPLETED)
      throw new IllegalStateException(
          "Bill status must not be COMPLETED to set consumption and charge in bill");
    Objects.requireNonNull(totalConsumption, "totalConsumption must not be null");
    Objects.requireNonNull(totalCharge, "totalCharge must not be null");
    if (totalConsumption.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("totalConsumption must not be below ZERO (0)");
    if (totalCharge.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("totalCharge must not be below ZERO (0)");
    this.totalConsumption = totalConsumption;
    this.totalCharge = totalCharge;
  }

  /**
   * Takes the items of an edited bill template. A COMPLETED period never changes. A VARIABLE amount
   * already completed in this period is kept while the item stays VARIABLE.
   */
  public void replaceItems(List<BillItem> templateItems) {
    if (isClosed()) throw new BillingPeriodClosedException();
    if (templateItems == null || templateItems.isEmpty())
      throw new IllegalArgumentException("itemsToCharge must not be null or empty");
    var current =
        itemsToCharge.stream()
            .collect(Collectors.toMap(BillMonthlyItem::getBillItemId, item -> item));
    this.itemsToCharge =
        new ArrayList<>(
            templateItems.stream().map(item -> toPeriodItem(item, current.get(item.getId()))).toList());
  }

  private static BillMonthlyItem toPeriodItem(BillItem templateItem, BillMonthlyItem currentItem) {
    var keepsCompletedAmount =
        templateItem.getFeeMode() == FeeMode.VARIABLE
            && currentItem != null
            && currentItem.getFeeMode() == FeeMode.VARIABLE
            && currentItem.getFeeAmount().signum() > 0;
    if (!keepsCompletedAmount) return BillMonthlyItem.createFromBillItem(templateItem);
    return BillMonthlyItem.reconstitute(
        templateItem.getId(), templateItem.getChargeType(), FeeMode.VARIABLE, currentItem.getFeeAmount());
  }

  /** A COMPLETED period is closed: its readings, invoice and membership cannot change. */
  public boolean isClosed() {
    return this.billStatus == BillStatus.COMPLETED;
  }

  public void markAsCompleted() {
    if (this.billStatus == BillStatus.COMPLETED)
      throw new IllegalStateException("Bill status must not be COMPLETED to mark as completed");
    Objects.requireNonNull(this.totalConsumption, "totalConsumption must not be null");
    Objects.requireNonNull(this.totalCharge, "totalCharge must not be null");
    Objects.requireNonNull(this.consumptionInBill, "consumptionInBill must not be null");
    Objects.requireNonNull(this.chargeInBill, "chargeInBill must not be null");
    this.billStatus = BillStatus.COMPLETED;
  }

  /**
   * Opens a new billing period for the given bill. The period is decided by the caller (the
   * application layer owns the calendar rule); consumption and charge in bill start at ZERO and are
   * registered later through {@link #setConsumptionInBill} once the utility invoice arrives.
   */
  public static BillMonthly create(Bill bill, YearMonth billingPeriod) {
    Objects.requireNonNull(bill, "bill must not be null");
    List<BillMonthlyItem> items =
        bill.getStructureOfItems().stream()
            .map(BillMonthlyItem::createFromBillItem)
            .collect(Collectors.toList());
    return new BillMonthly(
        Id.generate(),
        bill,
        billingPeriod,
        null,
        items,
        null,
        null,
        null,
        null,
        BillStatus.IN_PROGRESS,
        PaymentStatus.NOT_PAYED,
        null,
        null);
  }

  public static BillMonthly reconstitute(
      Id id,
      Id billId,
      YearMonth billingPeriod,
      String name,
      List<BillMonthlyItem> itemsToCharge,
      BigDecimal consumptionInBill,
      BigDecimal chargeInBill,
      BigDecimal totalConsumption,
      BigDecimal totalCharge,
      BillStatus billStatus,
      PaymentStatus paymentStatus,
      String billFileId,
      String paymentFileId) {
    return new BillMonthly(
        id,
        billId,
        billingPeriod,
        name,
        itemsToCharge,
        consumptionInBill,
        chargeInBill,
        totalConsumption,
        totalCharge,
        billStatus,
        paymentStatus,
        billFileId,
        paymentFileId);
  }
}
