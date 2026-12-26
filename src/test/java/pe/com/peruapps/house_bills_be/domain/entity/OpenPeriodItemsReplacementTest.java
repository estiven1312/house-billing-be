package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodClosedException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class OpenPeriodItemsReplacementTest {

  private final BillItem energy =
      BillItem.create("", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.5"));
  private final BillItem lighting =
      BillItem.create("", "Common lighting", ChargeType.GENERAL, FeeMode.VARIABLE, null);

  private BillMonthly openPeriod() {
    var bill =
        Bill.create(new Id("property-1"), "Light", "Monthly light",
            new BillType("Electricity", "Power", "kWh"), List.of(energy, lighting));
    return BillMonthly.create(bill, YearMonth.of(2026, 12));
  }

  private static BigDecimal amountOf(BillMonthly period, BillItem item) {
    return period.getItemsToCharge().stream()
        .filter(monthly -> monthly.getBillItemId().equals(item.getId()))
        .findFirst().orElseThrow().getFeeAmount();
  }

  @Test
  void anOpenPeriodTakesTheTemplateItems() {
    // given
    var period = openPeriod();
    var newEnergy = BillItem.reconstitute(energy.getId(), "", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.6"));
    var water = BillItem.create("", "Water pump", ChargeType.PER_TENANT, FeeMode.FIXED, new BigDecimal("5"));

    // when
    period.replaceItems(List.of(newEnergy, water));

    // then
    assertAll(
        () -> assertEquals(2, period.getItemsToCharge().size()),
        () -> assertEquals(new BigDecimal("0.6"), amountOf(period, newEnergy)),
        () -> assertEquals(new BigDecimal("5"), amountOf(period, water)));
  }

  @Test
  void aVariableAmountAlreadyCompletedInThePeriodIsKept() {
    // given
    var period = openPeriod();
    period.getItemsToCharge().stream()
        .filter(item -> item.getBillItemId().equals(lighting.getId()))
        .forEach(item -> item.changeFeeAmount(new BigDecimal("12")));

    // when
    period.replaceItems(List.of(energy, lighting));

    // then
    assertEquals(new BigDecimal("12"), amountOf(period, lighting));
  }

  @Test
  void aCompletedPeriodNeverChanges() {
    // given
    var completed =
        BillMonthly.reconstitute(new Id("bm-1"), new Id("bill-1"), YearMonth.of(2026, 11), "Light",
            List.of(BillMonthlyItem.createFromBillItem(energy)), null, null, null, null,
            BillStatus.COMPLETED, null, null, null);

    // when / then
    assertThrows(BillingPeriodClosedException.class, () -> completed.replaceItems(List.of(lighting)));
    assertEquals(List.of(energy.getId()), completed.getItemsToCharge().stream().map(BillMonthlyItem::getBillItemId).toList());
  }

  @Test
  void aTenantBillGetsOneFeeItemPerPeriodItem() {
    // given
    var period = openPeriod();
    var tenantBill =
        TenantBillMonthly.create(period.getId(), new Id("tenant-1"), BigDecimal.ZERO, null, null,
            null, null, null, period.getItemsToCharge());
    var water = BillItem.create("", "Water pump", ChargeType.PER_TENANT, FeeMode.FIXED, new BigDecimal("5"));
    period.replaceItems(List.of(water));

    // when
    tenantBill.replaceFeeItems(period.getItemsToCharge());

    // then
    assertAll(
        () -> assertEquals(List.of(water.getId()),
            tenantBill.getFeeItems().stream().map(TenantBillMonthlyItem::getBillMonthlyItemId).toList()),
        () -> assertEquals(BigDecimal.ZERO, tenantBill.getFeeItems().getFirst().getFeeAmountCharged()));
  }
}
