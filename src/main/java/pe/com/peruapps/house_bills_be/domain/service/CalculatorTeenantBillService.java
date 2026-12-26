package pe.com.peruapps.house_bills_be.domain.service;

import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.PendingVariableItemsException;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CalculatorTeenantBillService {

  public void calculateTenantBills(BillMonthly billMonthly, List<TenantBillMonthly> tenantBills) {
    if (billMonthly == null) throw new IllegalArgumentException("billMonthly must not be null");
    if (tenantBills == null) throw new IllegalArgumentException("tenantBills must not be null");
    if (billMonthly.getBillStatus() != BillStatus.FULFILLED)
      throw new IllegalStateException("billMonthly must be in DECLARED status");
    validateTenants(tenantBills);
    validateNoPendingVariableItems(billMonthly);
    calculateTenantFee(billMonthly, tenantBills);
    calculateExtraChargesOrDiscounts(billMonthly, tenantBills);
    setTotalConsumptionInBill(billMonthly, tenantBills);
    billMonthly.markAsCompleted();
  }

  /** A VARIABLE item still at 0 waits for the month's invoice, so nothing can be split yet. */
  private void validateNoPendingVariableItems(BillMonthly billMonthly) {
    var pending =
        billMonthly.getItemsToCharge().stream()
            .filter(item -> item.getFeeMode() == FeeMode.VARIABLE && item.getFeeAmount().signum() == 0)
            .map(BillMonthlyItem::getBillItemId)
            .toList();
    if (!pending.isEmpty()) throw new PendingVariableItemsException(pending);
  }

  private void validateTenants(List<TenantBillMonthly> tenants) {
    for (var t : tenants) {
      if (t.getStatus() != TenantBillStatus.FULFILLED)
        throw new IllegalStateException("All tenant bills must be in FULFILLED status");
    }
  }

  private void setTotalConsumptionInBill(
      BillMonthly billMonthly, List<TenantBillMonthly> tenantBills) {
    var totalConsumption =
        tenantBills.stream()
            .reduce(
                BigDecimal.ZERO,
                (sum, tenantBill) ->
                    sum.add(
                        tenantBill
                            .getCurrentMonthMeasure()
                            .subtract(tenantBill.getLastMonthMeasure())),
                BigDecimal::add);
    var totalCharge =
        tenantBills.stream()
            .reduce(
                BigDecimal.ZERO,
                (sum, tenantBill) -> sum.add(tenantBill.getFinalTotalFee()),
                BigDecimal::add);
    billMonthly.calculateConsumptionAndCharge(totalConsumption, totalCharge);
  }

  private void calculateExtraChargesOrDiscounts(
      BillMonthly billMonthly, List<TenantBillMonthly> tenantBills) {
    var total =
        tenantBills.stream()
            .reduce(
                BigDecimal.ZERO,
                (sum, tenantBill) -> sum.add(tenantBill.getCalculatedFee()),
                BigDecimal::add);
    var difference = billMonthly.getChargeInBill().subtract(total);
    var numberOfTenants = tenantBills.size();
    var extraChargeOrDiscountPerTenant =
        difference.divide(BigDecimal.valueOf(numberOfTenants), RoundingMode.CEILING);
    for (var tenantBill : tenantBills) {
      tenantBill.setDeficitsOrSurpluses(extraChargeOrDiscountPerTenant);
      tenantBill.setFinalTotalFee(
          tenantBill.getCalculatedFee().add(extraChargeOrDiscountPerTenant));
    }
  }

  private void calculateTenantFee(BillMonthly billMonthly, List<TenantBillMonthly> teenantBills) {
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
        teenantBillItem.setFeeAmountCharged(feeAmountCharged);
        feeAmount = feeAmount.add(feeAmountCharged);
      }
      teenantBill.setCalculatedFee(feeAmount);
    }
  }
}
