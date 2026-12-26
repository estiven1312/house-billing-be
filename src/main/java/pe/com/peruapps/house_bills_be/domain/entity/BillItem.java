package pe.com.peruapps.house_bills_be.domain.entity;

import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;

@Getter
public class BillItem {
  private final Id id;
  private String description;
  private String label;
  private ChargeType chargeType;
  private FeeMode feeMode;
  private BigDecimal feeAmount;

  private BillItem(
      Id id,
      String description,
      String label,
      ChargeType chargeType,
      FeeMode feeMode,
      BigDecimal feeAmount) {
    this.id = id;
    setDescription(description);
    setLabel(label);
    setChargeType(chargeType);
    setFeeMode(feeMode);
    setFeeAmount(feeAmount);
  }

  public static BillItem create(
      String description,
      String label,
      ChargeType chargeType,
      FeeMode feeMode,
      BigDecimal feeAmount) {
    Id id = Id.generate();
    return new BillItem(id, description, label, chargeType, feeMode, feeAmount);
  }

  public static BillItem reconstitute(
      Id id,
      String description,
      String label,
      ChargeType chargeType,
      FeeMode feeMode,
      BigDecimal feeAmount) {
    return new BillItem(id, description, label, chargeType, feeMode, feeAmount);
  }

  /**
   * A FIXED fee must be greater than 0. A VARIABLE fee may be 0 (or absent, stored as 0): it means
   * "pending", to be completed from each month's invoice.
   */
  private void setFeeAmount(BigDecimal fee) {
    if (feeMode == FeeMode.FIXED) {
      if (fee == null || fee.signum() <= 0)
        throw new InvalidBillException("A FIXED fee amount must be greater than 0");
      this.feeAmount = fee;
      return;
    }
    if (fee == null) {
      this.feeAmount = BigDecimal.ZERO;
      return;
    }
    if (fee.signum() < 0) throw new InvalidBillException("The fee amount cannot be negative");
    this.feeAmount = fee;
  }

  private void setChargeType(ChargeType type) {
    if (type == null) throw new InvalidBillException("The item charge type is required");
    this.chargeType = type;
  }

  private void setFeeMode(FeeMode mode) {
    if (mode == null) throw new InvalidBillException("The item fee mode is required");
    this.feeMode = mode;
  }

  private void setLabel(String label) {
    if (label == null || label.isBlank()) throw new InvalidBillException("The item label is required");
    this.label = label;
  }

  private void setDescription(String description) {
    this.description = description == null || description.isBlank() ? "" : description;
  }
}
