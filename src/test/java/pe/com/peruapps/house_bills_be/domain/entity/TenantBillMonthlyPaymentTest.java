package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class TenantBillMonthlyPaymentTest {

  private static final Instant FIRST = Instant.parse("2027-01-05T10:00:00Z");
  private static final Instant SECOND = Instant.parse("2027-01-06T10:00:00Z");

  private TenantBillMonthly bill() {
    return TenantBillMonthly.create(
        new Id("bm-1"), new Id("tenant-1"), null, null, null, null, null, null, List.of());
  }

  @Test
  void aNewTenantBillIsNotPaid() {
    // given / when
    var bill = bill();

    // then
    assertAll(
        () -> assertFalse(bill.isPaid()),
        () -> assertNull(bill.getPaidAt()),
        () -> assertNull(bill.getPaymentBillFileId()));
  }

  @Test
  void markingAsPaidWithoutAProofIsAccepted() {
    // given
    var bill = bill();

    // when
    bill.markAsPaid(FIRST, null);

    // then
    assertAll(
        () -> assertTrue(bill.isPaid()),
        () -> assertEquals(FIRST, bill.getPaidAt()),
        () -> assertNull(bill.getPaymentBillFileId()));
  }

  @Test
  void aProofUploadedLaterIsLinkedAndTheDateUpdated() {
    // given
    var bill = bill();
    bill.markAsPaid(FIRST, null);

    // when
    bill.markAsPaid(SECOND, "file-1");

    // then
    assertAll(
        () -> assertEquals(SECOND, bill.getPaidAt()),
        () -> assertEquals("file-1", bill.getPaymentBillFileId()));
  }

  @Test
  void aNewProofReplacesThePreviousOne() {
    // given
    var bill = bill();
    bill.markAsPaid(FIRST, "file-1");

    // when
    bill.markAsPaid(SECOND, "file-2");

    // then
    assertEquals("file-2", bill.getPaymentBillFileId());
  }

  @Test
  void markingAgainWithoutAProofKeepsTheExistingProof() {
    // given
    var bill = bill();
    bill.markAsPaid(FIRST, "file-1");

    // when
    bill.markAsPaid(SECOND, null);

    // then
    assertAll(
        () -> assertEquals(SECOND, bill.getPaidAt()),
        () -> assertEquals("file-1", bill.getPaymentBillFileId()));
  }
}
