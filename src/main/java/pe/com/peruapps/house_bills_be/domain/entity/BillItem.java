package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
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
      BigDecimal bigDecimal) {
    Id id = Id.generate();
    return new BillItem(id, description, label, chargeType, feeMode, bigDecimal);
  }

  public static BillItem reconstitute(
      Id id,
      String description,
      String label,
      ChargeType chargeType,
      FeeMode feeMode,
      BigDecimal bigDecimal) {
    return new BillItem(id, description, label, chargeType, feeMode, bigDecimal);
  }

  private void setFeeAmount(BigDecimal fee) {
    if (fee == null) throw new IllegalArgumentException("feeAmount must not be null");
    if (fee.compareTo(BigDecimal.ZERO) <= 0)
      throw new IllegalArgumentException("feeAmount must not be below or equals to ZERO (0)");
    this.feeAmount = fee;
  }

  private void setChargeType(ChargeType type) {
    if (type == null) throw new IllegalArgumentException("chargeType must not be null");
    this.chargeType = type;
  }

  private void setFeeMode(FeeMode mode) {
    if (mode == null) throw new IllegalArgumentException("feeMode must not be null");
    this.feeMode = mode;
  }

  private void setLabel(String label) {
    if (label == null) throw new IllegalArgumentException("label must not be null");
    if (label.isEmpty()) throw new IllegalArgumentException("label must not be empty");
    this.label = label;
  }

  private void setDescription(String description) {
    if (description != null && !description.isEmpty()) {
      this.description = description;
    } else {
      this.description = "";
    }
  }
}
