package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PreviousReadingSource;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class ReconstituteTest {

  @Test
  void tenantKeepsEveryStoredField() {
    // given
    Id id = new Id("tenant-1");
    LocalDate moveIn = LocalDate.of(2026, 1, 1);
    LocalDate moveOut = LocalDate.of(2026, 12, 31);
    TypeIdentifierDocument type = TypeIdentifierDocument.values()[0];

    // when
    Tenant tenant =
        Tenant.reconstitute(
            id, new Id("property-1"), new Id("user-1"), false, moveIn, moveOut, "12345678", type);

    // then
    assertAll(
        () -> assertEquals(id, tenant.getId()),
        () -> assertEquals(new Id("property-1"), tenant.getPropertyId()),
        () -> assertEquals(new Id("user-1"), tenant.getUserId()),
        () -> assertFalse(tenant.getIsActive()),
        () -> assertEquals(moveIn, tenant.getMoveInDate()),
        () -> assertEquals(moveOut, tenant.getMoveOutDate()),
        () -> assertEquals("12345678", tenant.getIdentifierDocumentNumber()),
        () -> assertEquals(type, tenant.getIdentifierDocumentType()));
  }

  @Test
  void propertyKeepsEveryStoredFieldIncludingInactive() {
    // given
    Id id = new Id("property-1");

    // when
    Property property =
        Property.reconstitute(
            id, "Tower", "Main St 1", "desc", new Id("admin-1"), "photo-1", Boolean.FALSE, null, null);

    // then
    assertAll(
        () -> assertEquals(id, property.getId()),
        () -> assertEquals("Tower", property.getName()),
        () -> assertEquals("Main St 1", property.getAddress()),
        () -> assertEquals("desc", property.getDescription()),
        () -> assertEquals(new Id("admin-1"), property.getAdminId()),
        () -> assertEquals("photo-1", property.getPhotoId()),
        () -> assertEquals(Boolean.FALSE, property.getActive()));
  }

  @Test
  void tenantBillMonthlyKeepsEveryStoredFieldIncludingObservationAndStatus() {
    // given
    Id id = new Id("tbm-1");
    List<TenantBillMonthlyItem> items =
        List.of(TenantBillMonthlyItem.reconstitute(new Id("item-1"), new Id("bmi-1"), new BigDecimal("3.50")));

    // when
    TenantBillMonthly bill =
        TenantBillMonthly.reconstitute(
            id,
            new Id("bm-1"),
            new Id("tenant-1"),
            new BigDecimal("100.5"),
            new BigDecimal("120.25"),
            "file-1",
            new BigDecimal("40.00"),
            new BigDecimal("-1.10"),
            new BigDecimal("38.90"),
            items,
            "adjusted",
            TenantBillStatus.FULFILLED,
            PaymentStatus.PAYED,
            Instant.parse("2027-01-05T10:00:00Z"),
            PreviousReadingSource.MANUAL);

    // then
    assertAll(
        () -> assertEquals(id, bill.getId()),
        () -> assertEquals(new Id("bm-1"), bill.getBillMonthlyId()),
        () -> assertEquals(new Id("tenant-1"), bill.getTenantId()),
        () -> assertEquals(new BigDecimal("100.5"), bill.getLastMonthMeasure()),
        () -> assertEquals(new BigDecimal("120.25"), bill.getCurrentMonthMeasure()),
        () -> assertEquals("file-1", bill.getPaymentBillFileId()),
        () -> assertEquals(new BigDecimal("40.00"), bill.getCalculatedFee()),
        () -> assertEquals(new BigDecimal("-1.10"), bill.getDeficitsOrSurpluses()),
        () -> assertEquals(new BigDecimal("38.90"), bill.getFinalTotalFee()),
        () -> assertEquals(items, bill.getFeeItems()),
        () -> assertEquals("adjusted", bill.getObservation()),
        () -> assertEquals(TenantBillStatus.FULFILLED, bill.getStatus()),
        () -> assertEquals(PaymentStatus.PAYED, bill.getPaymentStatus()),
        () -> assertEquals(PreviousReadingSource.MANUAL, bill.getPreviousReadingSource()),
        () -> assertEquals(Instant.parse("2027-01-05T10:00:00Z"), bill.getPaidAt()));
  }
}
