package pe.com.peruapps.house_bills_be.application.command;

import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.util.List;

public record CreateBillCommand(
    Id propertyId, String name, String description, BillType type, List<BillItem> items) {

  public record BillItem(
      String description,
      String label,
      ChargeType chargeType,
      FeeMode feeMode,
      BigDecimal feeAmount) {}
}
