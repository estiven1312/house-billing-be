package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Getter
@EqualsAndHashCode
public class BillMonthly {

  private Id id;
  private final Id billId;
  private final LocalDateTime timestamp;
  private final String name;
  private final List<BillMonthlyItem> itemsToCharge;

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
      LocalDateTime timestamp,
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
    this.timestamp = Objects.requireNonNullElse(timestamp, LocalDateTime.now());
    this.name =
        Objects.requireNonNullElse(
            name,
            "Bill %s"
                .formatted(
                    bill.getType().label()
                        + " - "
                        + timestamp.getMonth().name()
                        + " - "
                        + timestamp.getYear()));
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
      LocalDateTime timestamp,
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
    this.timestamp = Objects.requireNonNullElse(timestamp, LocalDateTime.now());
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
    if(fileId.isEmpty()) throw new IllegalArgumentException("fileId must not be empty");
    this.paymentFileId = fileId;
    this.paymentStatus = PaymentStatus.PAYED;

  }

  public void updateBillFileId(String billFileId) {
    this.billFileId = Objects.requireNonNull(billFileId, "billFileId must not be null");
  }

  public void setConsumptionInBill(BigDecimal chargeInBill, BigDecimal consumptionInBill) {
    if (this.billStatus != BillStatus.IN_PROGRESS)
      throw new IllegalStateException(
          "Bill status must be IN_PROGRESS to set consumption and charge in bill");
    Objects.requireNonNull(consumptionInBill, "consumptionInBill must not be null");
    Objects.requireNonNull(chargeInBill, "chargeInBill must not be null");
    if (consumptionInBill.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("consumptionInBill must not be below ZERO (0)");
    if (chargeInBill.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("chargeInBill must not be below ZERO (0)");
    this.consumptionInBill = consumptionInBill;
    this.chargeInBill = chargeInBill;
  }

  public void setCalculatedConsumptionAndCharge(
      BigDecimal totalConsumption, BigDecimal totalCharge) {
    if (this.billStatus != BillStatus.IN_PROGRESS)
      throw new IllegalStateException(
          "Bill status must be IN_PROGRESS to set calculated consumption and charge");
    Objects.requireNonNull(totalConsumption, "totalConsumption must not be null");
    Objects.requireNonNull(totalCharge, "totalCharge must not be null");
    if (totalConsumption.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("totalConsumption must not be below ZERO (0)");
    if (totalCharge.compareTo(BigDecimal.ZERO) < 0)
      throw new IllegalArgumentException("totalCharge must not be below ZERO (0)");
    this.totalConsumption = totalConsumption;
    this.totalCharge = totalCharge;
  }

  public void markAsCompleted() {
    if (this.billStatus != BillStatus.IN_PROGRESS)
      throw new IllegalStateException("Bill status must be IN_PROGRESS to mark as completed");
    this.billStatus = BillStatus.COMPLETED;
  }

  public static BillMonthly create(Bill bill) {
    List<BillMonthlyItem> items =
        bill.getStructureOfItems().stream()
            .map(
                item -> {
                  BigDecimal fee =
                      item.getFeeMode() == FeeMode.FIXED ? item.getFeeAmount() : BigDecimal.ZERO;
                  return BillMonthlyItem.create(item, fee);
                })
            .collect(Collectors.toList());
    return new BillMonthly(
        Id.generate(),
        bill,
        LocalDateTime.now(),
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
      LocalDateTime timestamp,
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
        timestamp,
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
