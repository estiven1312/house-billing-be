package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.TenantDocument;

@Component
public class TenantDocumentMapper {

  public TenantDocument toDocument(Tenant tenant) {
    return new TenantDocument(
        tenant.getId().value(),
        tenant.getPropertyId().value(),
        tenant.getUserId().value(),
        tenant.getIsActive(),
        tenant.getMoveInDate(),
        tenant.getMoveOutDate(),
        tenant.getIdentifierDocumentNumber(),
        tenant.getIdentifierDocumentType().name());
  }

  public Tenant toDomain(TenantDocument document) {
    return Tenant.reconstitute(
        new Id(document.id()),
        new Id(document.propertyId()),
        new Id(document.userId()),
        document.active(),
        document.moveInDate(),
        document.moveOutDate(),
        document.identifierDocumentNumber(),
        TypeIdentifierDocument.valueOf(document.identifierDocumentType()));
  }
}
