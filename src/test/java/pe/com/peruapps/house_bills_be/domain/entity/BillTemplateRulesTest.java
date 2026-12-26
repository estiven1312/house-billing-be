package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class BillTemplateRulesTest {

  private static final BillType ELECTRICITY = new BillType("Electricity", "Power", "kWh");

  private static BillItem item(FeeMode mode, String amount) {
    return BillItem.create(
        "Energy", "kWh", ChargeType.PER_CONSUME, mode, amount == null ? null : new BigDecimal(amount));
  }

  private static String rejection(FeeMode mode, String amount) {
    return assertThrows(InvalidBillException.class, () -> item(mode, amount)).getMessage();
  }

  @Test
  void aBillCannotHoldTwoItemsWithTheSameId() {
    // given
    var energy = item(FeeMode.FIXED, "0.85");
    var bill = Bill.create(new Id("property-1"), "Light", "Monthly light", ELECTRICITY, List.of(energy));

    // when
    var error =
        assertThrows(
            InvalidBillException.class,
            () -> bill.update("Light", "Monthly light", ELECTRICITY, List.of(energy, energy)));

    // then
    assertAll(
        () -> assertEquals("Each item of a bill must have a different id", error.getMessage()),
        () -> assertEquals(1, bill.getStructureOfItems().size()));
  }

  @Test
  void aFixedFeeMustBeGreaterThanZero() {
    assertAll(
        () -> assertEquals("A FIXED fee amount must be greater than 0", rejection(FeeMode.FIXED, "0")),
        () -> assertEquals("A FIXED fee amount must be greater than 0", rejection(FeeMode.FIXED, null)),
        () -> assertEquals("A FIXED fee amount must be greater than 0", rejection(FeeMode.FIXED, "-1")));
  }

  @Test
  void aFixedFeeAboveZeroIsAccepted() {
    assertEquals(new BigDecimal("0.85"), item(FeeMode.FIXED, "0.85").getFeeAmount());
  }

  @Test
  void aVariableFeeAcceptsZeroAndNoAmountAsPending() {
    assertAll(
        () -> assertEquals(BigDecimal.ZERO, item(FeeMode.VARIABLE, "0").getFeeAmount()),
        () -> assertEquals(BigDecimal.ZERO, item(FeeMode.VARIABLE, null).getFeeAmount()),
        () -> assertEquals(new BigDecimal("40"), item(FeeMode.VARIABLE, "40").getFeeAmount()));
  }

  @Test
  void aVariableFeeCannotBeNegative() {
    assertEquals("The fee amount cannot be negative", rejection(FeeMode.VARIABLE, "-0.01"));
  }

  @Test
  void anItemNeedsALabelChargeTypeAndFeeMode() {
    assertAll(
        () -> assertEquals("The item label is required",
            assertThrows(InvalidBillException.class,
                () -> BillItem.create("", " ", ChargeType.GENERAL, FeeMode.FIXED, BigDecimal.TEN)).getMessage()),
        () -> assertEquals("The item charge type is required",
            assertThrows(InvalidBillException.class,
                () -> BillItem.create("", "Water", null, FeeMode.FIXED, BigDecimal.TEN)).getMessage()),
        () -> assertEquals("The item fee mode is required",
            assertThrows(InvalidBillException.class,
                () -> BillItem.create("", "Water", ChargeType.GENERAL, null, BigDecimal.TEN)).getMessage()));
  }

  @Test
  void aBillNeedsANameADescriptionAndAtLeastOneItem() {
    var items = List.of(item(FeeMode.FIXED, "1"));
    assertAll(
        () -> assertEquals("The bill name is required",
            assertThrows(InvalidBillException.class,
                () -> Bill.create(new Id("p"), " ", "d", ELECTRICITY, items)).getMessage()),
        () -> assertEquals("The bill description is required",
            assertThrows(InvalidBillException.class,
                () -> Bill.create(new Id("p"), "Light", null, ELECTRICITY, items)).getMessage()),
        () -> assertEquals("The bill type is required",
            assertThrows(InvalidBillException.class,
                () -> Bill.create(new Id("p"), "Light", "d", null, items)).getMessage()),
        () -> assertEquals("A bill needs at least one item",
            assertThrows(InvalidBillException.class,
                () -> Bill.create(new Id("p"), "Light", "d", ELECTRICITY, List.of())).getMessage()));
  }

  @Test
  void aBillTypeNeedsALabelADescriptionAndAUnit() {
    assertAll(
        () -> assertEquals("The bill type label is required",
            assertThrows(InvalidBillException.class, () -> new BillType("", "Power", "kWh")).getMessage()),
        () -> assertEquals("The bill type description is required",
            assertThrows(InvalidBillException.class, () -> new BillType("Electricity", null, "kWh")).getMessage()),
        () -> assertEquals("The bill type unit is required",
            assertThrows(InvalidBillException.class, () -> new BillType("Electricity", "Power", " ")).getMessage()));
  }

  @Test
  void updatingABillReplacesItsContentButKeepsItsIdentity() {
    // given
    var bill = Bill.create(new Id("p"), "Light", "Monthly light", ELECTRICITY, List.of(item(FeeMode.FIXED, "1")));
    var water = new BillType("Water", "Water service", "m3");
    var items = List.of(item(FeeMode.VARIABLE, null), item(FeeMode.FIXED, "2"));

    // when
    bill.update("Water", "Monthly water", water, items);

    // then
    assertAll(
        () -> assertEquals(new Id("p"), bill.getPropertyId()),
        () -> assertEquals("Water", bill.getName()),
        () -> assertEquals("Monthly water", bill.getDescription()),
        () -> assertEquals(water, bill.getType()),
        () -> assertEquals(items, bill.getStructureOfItems()));
  }

  @Test
  void anInvalidUpdateChangesNothing() {
    // given
    var original = List.of(item(FeeMode.FIXED, "1"));
    var bill = Bill.create(new Id("p"), "Light", "Monthly light", ELECTRICITY, original);

    // when
    assertThrows(InvalidBillException.class, () -> bill.update("Water", "Monthly water", ELECTRICITY, List.of()));

    // then
    assertAll(
        () -> assertEquals("Light", bill.getName()),
        () -> assertEquals(original, bill.getStructureOfItems()));
  }

  @Test
  void perTenantChargesTheFeeToEveryTenant() {
    var monthly = BillMonthlyItem.reconstitute(new Id("i"), ChargeType.PER_TENANT, FeeMode.FIXED, new BigDecimal("15"));
    assertEquals(new BigDecimal("15"), ChargeType.PER_TENANT.calculateCharge(monthly, BigDecimal.TEN, BigDecimal.ONE, 4));
  }
}
