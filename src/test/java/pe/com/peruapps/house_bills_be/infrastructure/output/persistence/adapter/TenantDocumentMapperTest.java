package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PreviousReadingSource;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.TenantBillMonthlyDocument;

class TenantDocumentMapperTest {

  @Test
  void tenantKeepsEveryFieldInARoundTrip() {
    // given
    var mapper = new TenantDocumentMapper();
    var tenant =
        Tenant.createTenant(
            new Id("property-1"), new Id("user-1"), true, LocalDate.of(2026, 3, 1), null,
            "12345678", TypeIdentifierDocument.NATIONAL_ID);

    // when
    var restored = mapper.toDomain(mapper.toDocument(tenant));

    // then
    assertAll(
        () -> assertEquals(tenant.getId(), restored.getId()),
        () -> assertEquals(tenant.getPropertyId(), restored.getPropertyId()),
        () -> assertEquals(tenant.getUserId(), restored.getUserId()),
        () -> assertEquals(Boolean.TRUE, restored.getIsActive()),
        () -> assertEquals(LocalDate.of(2026, 3, 1), restored.getMoveInDate()),
        () -> assertNull(restored.getMoveOutDate()),
        () -> assertEquals("12345678", restored.getIdentifierDocumentNumber()),
        () -> assertEquals(TypeIdentifierDocument.NATIONAL_ID, restored.getIdentifierDocumentType()));
  }

  @Test
  void tenantBillMonthlyKeepsEveryFieldInARoundTrip() {
    // given
    var mapper = new TenantBillMonthlyDocumentMapper();
    var item = TenantBillMonthlyItem.reconstitute(new Id("tbmi-1"), new Id("bmi-1"), new BigDecimal("3.50"));
    var bill =
        TenantBillMonthly.reconstitute(
            new Id("tbm-1"), new Id("bm-1"), new Id("tenant-1"), new BigDecimal("100.5"),
            new BigDecimal("120.25"), "file-1", new BigDecimal("40.00"), new BigDecimal("-1.10"),
            new BigDecimal("38.90"), List.of(item), "adjusted", TenantBillStatus.FULFILLED,
            PaymentStatus.PAYED, Instant.parse("2027-01-05T10:00:00Z"), PreviousReadingSource.OPENING);

    // when
    var restored = mapper.toDomain(mapper.toDocument(bill));

    // then
    var restoredItem = restored.getFeeItems().getFirst();
    assertAll(
        () -> assertEquals(bill.getId(), restored.getId()),
        () -> assertEquals(bill.getBillMonthlyId(), restored.getBillMonthlyId()),
        () -> assertEquals(bill.getTenantId(), restored.getTenantId()),
        () -> assertEquals(new BigDecimal("100.5"), restored.getLastMonthMeasure()),
        () -> assertEquals(new BigDecimal("120.25"), restored.getCurrentMonthMeasure()),
        () -> assertEquals("file-1", restored.getPaymentBillFileId()),
        () -> assertEquals(new BigDecimal("40.00"), restored.getCalculatedFee()),
        () -> assertEquals(new BigDecimal("-1.10"), restored.getDeficitsOrSurpluses()),
        () -> assertEquals(new BigDecimal("38.90"), restored.getFinalTotalFee()),
        () -> assertEquals("adjusted", restored.getObservation()),
        () -> assertEquals(TenantBillStatus.FULFILLED, restored.getStatus()),
        () -> assertEquals(PaymentStatus.PAYED, restored.getPaymentStatus()),
        () -> assertEquals(PreviousReadingSource.OPENING, restored.getPreviousReadingSource()),
        () -> assertEquals(Instant.parse("2027-01-05T10:00:00Z"), restored.getPaidAt()),
        () -> assertEquals(item.getId(), restoredItem.getId()),
        () -> assertEquals(item.getBillMonthlyItemId(), restoredItem.getBillMonthlyItemId()),
        () -> assertEquals(new BigDecimal("3.50"), restoredItem.getFeeAmountCharged()));
  }

  @Test
  void aTenantBillStoredBeforePaymentsExistedIsNotPaid() {
    // given
    var mapper = new TenantBillMonthlyDocumentMapper();
    var legacy =
        new TenantBillMonthlyDocument(
            "tbm-1", "bm-1", "tenant-1", BigDecimal.ZERO, BigDecimal.ONE, null, BigDecimal.ZERO,
            BigDecimal.ZERO, null, List.of(), null, "IN_PROGRESS", null, null, null);

    // when
    var restored = mapper.toDomain(legacy);

    // then
    assertAll(
        () -> assertEquals(false, restored.isPaid()),
        () -> assertNull(restored.getPaidAt()),
        () -> assertEquals(PreviousReadingSource.PREVIOUS_PERIOD, restored.getPreviousReadingSource()));
  }
}
