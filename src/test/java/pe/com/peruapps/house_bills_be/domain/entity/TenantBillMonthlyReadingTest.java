package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.PreviousReadingSource;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidReadingException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class TenantBillMonthlyReadingTest {

  private TenantBillMonthly billWithPrevious(String previous) {
    return TenantBillMonthly.create(
        new Id("bm-1"), new Id("tenant-1"), new BigDecimal(previous), null, null, null, null, null,
        List.of());
  }

  @Test
  void aNewTenantBillTakesItsPreviousReadingFromThePreviousPeriod() {
    // given / when
    var bill = billWithPrevious("4000");

    // then
    assertEquals(PreviousReadingSource.PREVIOUS_PERIOD, bill.getPreviousReadingSource());
  }

  @Test
  void aReadingAtOrAboveThePreviousOneIsSavedAndFulfilsTheBill() {
    // given
    var bill = billWithPrevious("4000");

    // when
    bill.registerCurrentMonthMeasure(new BigDecimal("4100"));

    // then
    assertAll(
        () -> assertEquals(new BigDecimal("4100"), bill.getCurrentMonthMeasure()),
        () -> assertEquals(TenantBillStatus.FULFILLED, bill.getStatus()),
        () -> assertEquals(new BigDecimal("100"), bill.getConsumption()));
  }

  @Test
  void aReadingBelowThePreviousOneIsRejectedWithItsReason() {
    // given
    var bill = billWithPrevious("4000");

    // when
    var error =
        assertThrows(
            InvalidReadingException.class,
            () -> bill.registerCurrentMonthMeasure(new BigDecimal("3999")));

    // then
    assertAll(
        () -> assertEquals("The reading cannot be lower than the previous reading (4000)", error.getMessage()),
        () -> assertEquals(TenantBillStatus.IN_PROGRESS, bill.getStatus()));
  }

  @Test
  void aNegativeReadingIsRejected() {
    // given
    var bill = billWithPrevious("0");

    // when / then
    var error =
        assertThrows(
            InvalidReadingException.class,
            () -> bill.registerCurrentMonthMeasure(new BigDecimal("-1")));
    assertEquals("The reading cannot be negative", error.getMessage());
  }

  @Test
  void aNewReadingReplacesThePreviousOneWhileOpen() {
    // given
    var bill = billWithPrevious("4000");
    bill.registerCurrentMonthMeasure(new BigDecimal("4100"));

    // when
    bill.registerCurrentMonthMeasure(new BigDecimal("4090"));

    // then
    assertEquals(new BigDecimal("4090"), bill.getCurrentMonthMeasure());
  }

  @Test
  void thePreviousReadingFollowsThePreviousPeriodsClosingReading() {
    // given
    var bill = billWithPrevious("0");

    // when
    boolean changed = bill.followPreviousPeriodReading(new BigDecimal("4100"));

    // then
    assertAll(
        () -> assertTrue(changed),
        () -> assertEquals(new BigDecimal("4100"), bill.getLastMonthMeasure()));
  }

  @Test
  void aPreviousReadingFromTheOpeningIsNeverOverwritten() {
    // given
    var bill = billWithPrevious("4102");
    bill.markPreviousReadingAsOpening();

    // when
    boolean changed = bill.followPreviousPeriodReading(new BigDecimal("0"));

    // then
    assertAll(
        () -> assertFalse(changed),
        () -> assertEquals(new BigDecimal("4102"), bill.getLastMonthMeasure()),
        () -> assertEquals(PreviousReadingSource.OPENING, bill.getPreviousReadingSource()));
  }

  @Test
  void theSameClosingReadingChangesNothing() {
    // given
    var bill = billWithPrevious("4100");

    // when / then
    assertFalse(bill.followPreviousPeriodReading(new BigDecimal("4100.0")));
  }

  @Test
  void aFollowedPreviousReadingAboveTheCurrentOneMakesTheReadingInconsistent() {
    // given
    var bill = billWithPrevious("0");
    bill.registerCurrentMonthMeasure(new BigDecimal("90"));

    // when
    bill.followPreviousPeriodReading(new BigDecimal("4100"));

    // then
    assertAll(
        () -> assertTrue(bill.isReadingInconsistent()),
        () -> assertEquals(new BigDecimal("90"), bill.getCurrentMonthMeasure()));
  }

  @Test
  void aBillWithoutAReadingIsNeverInconsistent() {
    // given
    var bill = billWithPrevious("0");

    // when
    bill.followPreviousPeriodReading(new BigDecimal("4100"));

    // then
    assertFalse(bill.isReadingInconsistent());
  }
}
