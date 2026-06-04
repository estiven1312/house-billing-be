package pe.com.peruapps.house_bills_be.domain.entity;

import java.math.BigDecimal;
import java.util.Objects;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

@Getter
public class BillMonthlyItem {
  private final Id billItemId;
  private ChargeType chargeType;
  private FeeMode feeMode;
  private BigDecimal feeAmount;


  private BillMonthlyItem(
      Id billItemId, ChargeType chargeType, FeeMode feeMode, BigDecimal feeAmount) {
    this.billItemId = billItemId;
    setChargeType(chargeType);
    setFeeMode(feeMode);
    setFeeAmount(feeAmount);
  }

  private void setChargeType(ChargeType chargeType) {
    this.chargeType = Objects.requireNonNull(chargeType, "chargeType must not be null");
  }

  private void setFeeMode(FeeMode feeMode) {
    this.feeMode = Objects.requireNonNull(feeMode, "feeMode must not be null");
  }

  private void setFeeAmount(BigDecimal feeAmount) {
    Objects.requireNonNull(feeAmount, "feeAmount must not be null");
    if (feeAmount.compareTo(BigDecimal.ZERO) <= 0)
      throw new IllegalArgumentException("feeAmount must not be below or equals to ZERO (0)");
    this.feeAmount = feeAmount;
  }

  public static BillMonthlyItem create(BillItem item, BigDecimal feeAmount) {
    if (item.getFeeMode() == FeeMode.FIXED && !item.getFeeAmount().equals(feeAmount)) {
      throw new IllegalArgumentException(
          "feeAmount must be equals to the one defined in the BillItem because FEEMODE is FIXED");
    }
    return new BillMonthlyItem(item.getId(), item.getChargeType(), item.getFeeMode(), feeAmount);
  }

  public static BillMonthlyItem reconstitute(
      Id billItemId, ChargeType chargeType, FeeMode feeMode, BigDecimal feeAmount) {
    return new BillMonthlyItem(billItemId, chargeType, feeMode, feeAmount);
  }

  public void changeFeeAmount(BigDecimal newFeeAmount) {
    if (feeMode == FeeMode.FIXED) {
      throw new IllegalStateException("Cannot change feeAmount because feeMode is FIXED");
    }
    setFeeAmount(newFeeAmount);
  }
}
