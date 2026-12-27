package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillDocument;

@Component
public class BillDocumentMapper {

  public BillDocument toDocument(Bill bill) {
    BillType type = bill.getType();
    return new BillDocument(
        bill.getId().value(),
        bill.getPropertyId().value(),
        bill.getName(),
        bill.getDescription(),
        new BillDocument.Type(type.label(), type.description(), type.unit()),
        bill.getStructureOfItems().stream().map(this::toDocument).toList(),
        bill.getDeletedAt().orElse(null),
        bill.getDeletedBy().map(Id::value).orElse(null));
  }

  public Bill toDomain(BillDocument document) {
    BillDocument.Type type = document.type();
    return Bill.reconstitute(
        new Id(document.id()),
        new Id(document.propertyId()),
        document.name(),
        document.description(),
        new BillType(type.label(), type.description(), type.unit()),
        document.items().stream().map(this::toDomain).toList(),
        document.deletedAt(),
        document.deletedBy() == null ? null : new Id(document.deletedBy()));
  }

  private BillDocument.Item toDocument(BillItem item) {
    return new BillDocument.Item(
        item.getId().value(),
        item.getDescription(),
        item.getLabel(),
        item.getChargeType().name(),
        item.getFeeMode().name(),
        item.getFeeAmount());
  }

  private BillItem toDomain(BillDocument.Item item) {
    return BillItem.reconstitute(
        new Id(item.id()),
        item.description(),
        item.label(),
        StoredChargeType.parse(item.chargeType()),
        FeeMode.valueOf(item.feeMode()),
        item.feeAmount());
  }
}
