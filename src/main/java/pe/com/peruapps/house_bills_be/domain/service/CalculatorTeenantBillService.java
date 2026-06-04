package pe.com.peruapps.house_bills_be.domain.service;

import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.entity.TeenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CalculatorTeenantBillService {

  public void calculateTenantBills(BillMonthly billMonthly, List<TeenantBillMonthly> teenantBills) {

    Map<Id, BillMonthlyItem> billMonthlyItemById =
        billMonthly.getItemsToCharge().stream()
            .collect(Collectors.toMap(BillMonthlyItem::getBillItemId, item -> item));
    BigDecimal totalConsumption =
        teenantBills.stream()
            .reduce(
                BigDecimal.ZERO,
                (sum, teenantBill) ->
                    sum.add(
                        teenantBill
                            .getCurrentMonthMeasure()
                            .subtract(teenantBill.getLastMonthMeasure())),
                BigDecimal::add);
    int numberOfTeenants = teenantBills.size();
    for (var teenantBill : teenantBills) {
      var teenantConsumption =
          teenantBill.getCurrentMonthMeasure().subtract(teenantBill.getLastMonthMeasure());
      var feeAmount = BigDecimal.ZERO;
      for (var teenantBillItem : teenantBill.getFeeItems()) {
        var billMonthlyItem = billMonthlyItemById.get(teenantBillItem.getBillMonthlyItemId());
        var feeAmountCharged =
            billMonthlyItem
                .getChargeType()
                .calculateCharge(
                    billMonthlyItem, totalConsumption, teenantConsumption, numberOfTeenants);
        feeAmount = feeAmount.add(feeAmountCharged);
      }
    }
  }
}
