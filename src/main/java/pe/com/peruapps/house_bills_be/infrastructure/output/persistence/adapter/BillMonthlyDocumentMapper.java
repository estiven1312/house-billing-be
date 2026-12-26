package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import java.time.YearMonth;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillMonthlyDocument;

@Component
public class BillMonthlyDocumentMapper {

  /** "yyyy-MM": the text form of {@link YearMonth}, sortable in month order. */
  public String toText(YearMonth billingPeriod) {
    return billingPeriod.toString();
  }

  public BillMonthlyDocument toDocument(BillMonthly bill) {
    return new BillMonthlyDocument(
        bill.getId().value(),
        bill.getBillId().value(),
        toText(bill.getBillingPeriod()),
        bill.getName(),
        bill.getItemsToCharge().stream().map(this::toDocument).toList(),
        bill.getConsumptionInBill(),
        bill.getChargeInBill(),
        bill.getTotalConsumption(),
        bill.getTotalCharge(),
        bill.getBillStatus().name(),
        bill.getPaymentStatus().name(),
        bill.getBillFileId(),
        bill.getPaymentFileId());
  }

  public BillMonthly toDomain(BillMonthlyDocument document) {
    return BillMonthly.reconstitute(
        new Id(document.id()),
        new Id(document.billId()),
        YearMonth.parse(document.billingPeriod()),
        document.name(),
        document.items().stream().map(this::toDomain).toList(),
        document.consumptionInBill(),
        document.chargeInBill(),
        document.totalConsumption(),
        document.totalCharge(),
        BillStatus.valueOf(document.billStatus()),
        PaymentStatus.valueOf(document.paymentStatus()),
        document.billFileId(),
        document.paymentFileId());
  }

  private BillMonthlyDocument.Item toDocument(BillMonthlyItem item) {
    return new BillMonthlyDocument.Item(
        item.getBillItemId().value(),
        item.getChargeType().name(),
        item.getFeeMode().name(),
        item.getFeeAmount());
  }

  private BillMonthlyItem toDomain(BillMonthlyDocument.Item item) {
    return BillMonthlyItem.reconstitute(
        new Id(item.billItemId()),
        StoredChargeType.parse(item.chargeType()),
        FeeMode.valueOf(item.feeMode()),
        item.feeAmount());
  }
}
