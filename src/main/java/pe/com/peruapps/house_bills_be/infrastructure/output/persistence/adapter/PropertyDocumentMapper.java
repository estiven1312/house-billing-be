package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.PropertyDocument;

@Component
public class PropertyDocumentMapper {

  public PropertyDocument toDocument(Property property) {
    return new PropertyDocument(
        property.getId().value(),
        property.getName(),
        property.getAddress(),
        property.getDescription(),
        property.getActive(),
        property.getAdminId().value(),
        property.getPhotoId(),
        property.getDeletedAt().orElse(null),
        property.getDeletedBy().map(Id::value).orElse(null));
  }

  public Property toDomain(PropertyDocument document) {
    return Property.reconstitute(
        new Id(document.id()),
        document.name(),
        document.address(),
        document.description(),
        new Id(document.adminId()),
        document.photoId(),
        document.active(),
        document.deletedAt(),
        document.deletedBy() == null ? null : new Id(document.deletedBy()));
  }
}
