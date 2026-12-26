package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class BillMonthlyDocumentMapperTest {

  private final BillMonthlyDocumentMapper mapper = new BillMonthlyDocumentMapper();

  @Test
  void shouldKeepEveryFieldInARoundTrip() {
    // given
    var item =
        BillMonthlyItem.reconstitute(
            new Id("item-1"), ChargeType.PER_CONSUME, FeeMode.VARIABLE, new BigDecimal("2.50"));
    var bill =
        BillMonthly.reconstitute(
            new Id("bm-1"),
            new Id("bill-1"),
            YearMonth.of(2027, 1),
            "Water bill",
            List.of(item),
            new BigDecimal("12.5"),
            new BigDecimal("30.00"),
            new BigDecimal("13.25"),
            new BigDecimal("31.10"),
            BillStatus.FULFILLED,
            PaymentStatus.PAYED,
            "file-1",
            "file-2");

    // when
    var document = mapper.toDocument(bill);
    var restored = mapper.toDomain(document);

    // then
    var restoredItem = restored.getItemsToCharge().getFirst();
    assertAll(
        () -> assertEquals("2027-01", document.billingPeriod()),
        () -> assertEquals(bill.getId(), restored.getId()),
        () -> assertEquals(bill.getBillId(), restored.getBillId()),
        () -> assertEquals(YearMonth.of(2027, 1), restored.getBillingPeriod()),
        () -> assertEquals("Water bill", restored.getName()),
        () -> assertEquals(new BigDecimal("12.5"), restored.getConsumptionInBill()),
        () -> assertEquals(new BigDecimal("30.00"), restored.getChargeInBill()),
        () -> assertEquals(new BigDecimal("13.25"), restored.getTotalConsumption()),
        () -> assertEquals(new BigDecimal("31.10"), restored.getTotalCharge()),
        () -> assertEquals(BillStatus.FULFILLED, restored.getBillStatus()),
        () -> assertEquals(PaymentStatus.PAYED, restored.getPaymentStatus()),
        () -> assertEquals("file-1", restored.getBillFileId()),
        () -> assertEquals("file-2", restored.getPaymentFileId()),
        () -> assertEquals(item.getBillItemId(), restoredItem.getBillItemId()),
        () -> assertEquals(item.getChargeType(), restoredItem.getChargeType()),
        () -> assertEquals(item.getFeeMode(), restoredItem.getFeeMode()),
        () -> assertEquals(new BigDecimal("2.50"), restoredItem.getFeeAmount()));
  }
}
