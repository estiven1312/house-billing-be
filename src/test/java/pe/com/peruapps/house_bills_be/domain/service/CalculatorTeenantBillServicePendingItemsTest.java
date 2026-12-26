package pe.com.peruapps.house_bills_be.domain.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.PendingVariableItemsException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class CalculatorTeenantBillServicePendingItemsTest {

  private final CalculatorTeenantBillService calculator = new CalculatorTeenantBillService();

  private static BillMonthly fulfilledPeriod(BillItem... items) {
    var bill =
        Bill.create(new Id("property-1"), "Light", "Monthly light",
            new BillType("Electricity", "Power", "kWh"), List.of(items));
    var period = BillMonthly.create(bill, YearMonth.of(2026, 12));
    period.setConsumptionInBill(new BigDecimal("60"), new BigDecimal("100"));
    return period;
  }

  private static TenantBillMonthly tenantBillOf(BillMonthly period) {
    var tenantBill =
        TenantBillMonthly.create(period.getId(), new Id("tenant-1"), BigDecimal.ZERO, null, null,
            null, null, null, period.getItemsToCharge());
    tenantBill.registerCurrentMonthMeasure(new BigDecimal("100"));
    return tenantBill;
  }

  @Test
  void aVariableItemStillAtZeroBlocksTheSplitAndNamesIt() {
    // given
    var energy = BillItem.create("", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.5"));
    var lighting = BillItem.create("", "Common lighting", ChargeType.GENERAL, FeeMode.VARIABLE, null);
    var period = fulfilledPeriod(energy, lighting);
    var tenantBill = tenantBillOf(period);

    // when
    var error =
        assertThrows(PendingVariableItemsException.class,
            () -> calculator.calculateTenantBills(period, List.of(tenantBill)));

    // then
    assertAll(
        () -> assertEquals(List.of(lighting.getId()), error.pendingItemIds()),
        () -> assertEquals("Some VARIABLE items are still pending: " + lighting.getId().value(), error.getMessage()),
        () -> assertEquals(BillStatus.FULFILLED, period.getBillStatus()),
        () -> assertEquals(0, BigDecimal.ZERO.compareTo(tenantBill.getCalculatedFee())));
  }

  @Test
  void aCompletedVariableItemLetsTheSplitRun() {
    // given
    var energy = BillItem.create("", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.5"));
    var lighting = BillItem.create("", "Common lighting", ChargeType.GENERAL, FeeMode.VARIABLE, null);
    var period = fulfilledPeriod(energy, lighting);
    period.getItemsToCharge().stream()
        .filter(item -> item.getBillItemId().equals(lighting.getId()))
        .forEach(item -> item.changeFeeAmount(new BigDecimal("10")));
    var tenantBill = tenantBillOf(period);

    // when
    calculator.calculateTenantBills(period, List.of(tenantBill));

    // then
    assertAll(
        () -> assertEquals(BillStatus.COMPLETED, period.getBillStatus()),
        () -> assertEquals(0, new BigDecimal("60").compareTo(tenantBill.getCalculatedFee())));
  }
}
