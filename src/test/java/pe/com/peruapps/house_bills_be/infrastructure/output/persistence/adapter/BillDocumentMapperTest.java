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
}
