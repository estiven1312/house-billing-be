package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PreviousReadingSource;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.TenantBillMonthlyDocument;

@Component
public class TenantBillMonthlyDocumentMapper {

  public TenantBillMonthlyDocument toDocument(TenantBillMonthly bill) {
    List<TenantBillMonthlyItem> items = Objects.requireNonNullElse(bill.getFeeItems(), List.of());
    return new TenantBillMonthlyDocument(
        bill.getId().value(),
        bill.getBillMonthlyId().value(),
        bill.getTenantId().value(),
        bill.getLastMonthMeasure(),
        bill.getCurrentMonthMeasure(),
        bill.getPaymentBillFileId(),
        bill.getCalculatedFee(),
        bill.getDeficitsOrSurpluses(),
        bill.getFinalTotalFee(),
        items.stream().map(this::toDocument).toList(),
        bill.getObservation(),
        bill.getStatus().name(),
        bill.getPaymentStatus().name(),
        bill.getPaidAt(),
        bill.getPreviousReadingSource().name());
  }

  public TenantBillMonthly toDomain(TenantBillMonthlyDocument document) {
    List<TenantBillMonthlyDocument.Item> items =
        Objects.requireNonNullElse(document.feeItems(), List.of());
    return TenantBillMonthly.reconstitute(
        new Id(document.id()),
        new Id(document.billMonthlyId()),
        new Id(document.tenantId()),
        document.lastMonthMeasure(),
        document.currentMonthMeasure(),
        document.paymentBillFileId(),
        document.calculatedFee(),
        document.deficitsOrSurpluses(),
        document.finalTotalFee(),
        items.stream().map(this::toDomain).toList(),
        document.observation(),
        TenantBillStatus.valueOf(document.status()),
        document.paymentStatus() == null ? null : PaymentStatus.valueOf(document.paymentStatus()),
        document.paidAt(),
        document.previousReadingSource() == null
            ? null
            : PreviousReadingSource.valueOf(document.previousReadingSource()));
  }

  private TenantBillMonthlyDocument.Item toDocument(TenantBillMonthlyItem item) {
    return new TenantBillMonthlyDocument.Item(
        item.getId().value(), item.getBillMonthlyItemId().value(), item.getFeeAmountCharged());
  }

  private TenantBillMonthlyItem toDomain(TenantBillMonthlyDocument.Item item) {
    return TenantBillMonthlyItem.reconstitute(
        new Id(item.id()), new Id(item.billMonthlyItemId()), item.feeAmountCharged());
  }
}
