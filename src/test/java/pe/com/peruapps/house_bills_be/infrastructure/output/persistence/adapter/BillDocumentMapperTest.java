package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class BillDocumentMapperTest {

  private final BillDocumentMapper mapper = new BillDocumentMapper();

  @Test
  void shouldKeepEveryFieldAndItemInARoundTrip() {
    // given
    var item =
        BillItem.create("Water", "W", ChargeType.PER_CONSUME, FeeMode.VARIABLE, new BigDecimal("2.50"));
    var bill =
        Bill.create(
            new Id("property-1"),
            "Water bill",
            "Monthly water",
            new BillType("Water", "Water service", "m3"),
            List.of(item));

    // when
    var restored = mapper.toDomain(mapper.toDocument(bill));

    // then
    var restoredItem = restored.getStructureOfItems().getFirst();
    assertAll(
        () -> assertEquals(bill.getId(), restored.getId()),
        () -> assertEquals(bill.getPropertyId(), restored.getPropertyId()),
        () -> assertEquals(bill.getName(), restored.getName()),
        () -> assertEquals(bill.getDescription(), restored.getDescription()),
        () -> assertEquals(bill.getType(), restored.getType()),
        () -> assertEquals(1, restored.getStructureOfItems().size()),
        () -> assertEquals(item.getId(), restoredItem.getId()),
        () -> assertEquals(item.getDescription(), restoredItem.getDescription()),
        () -> assertEquals(item.getLabel(), restoredItem.getLabel()),
        () -> assertEquals(item.getChargeType(), restoredItem.getChargeType()),
        () -> assertEquals(item.getFeeMode(), restoredItem.getFeeMode()),
        () -> assertEquals(new BigDecimal("2.50"), restoredItem.getFeeAmount()));
  }

  @Test
  void aStoredLegacyPerTeenantItemReadsBackAsPerTenant() {
    // given
    var document =
        new pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillDocument(
            "bill-1", "property-1", "Gas", "Monthly gas",
            new pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillDocument.Type("Gas", "Gas service", "m3"),
            List.of(new pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillDocument.Item(
                "item-1", "", "Maintenance", "PER_TEENANT", "FIXED", new BigDecimal("15"))), null, null);

    // when
    var restored = mapper.toDomain(document);

    // then
    assertEquals(ChargeType.PER_TENANT, restored.getStructureOfItems().getFirst().getChargeType());
  }

  @Test
  void aPerTenantItemIsStoredWithItsNewName() {
    // given
    var bill =
        Bill.create(
            new Id("property-1"), "Gas", "Monthly gas", new BillType("Gas", "Gas service", "m3"),
            List.of(BillItem.create("", "Maintenance", ChargeType.PER_TENANT, FeeMode.FIXED, new BigDecimal("15"))));

    // when / then
    assertEquals("PER_TENANT", mapper.toDocument(bill).items().getFirst().chargeType());
  }
}
