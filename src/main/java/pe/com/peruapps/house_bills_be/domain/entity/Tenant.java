package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.time.LocalDate;
import java.util.Objects;

@Getter
@Setter
public class Tenant {
  private Id id;
  private Id propertyId;
  private Id userId; // Composition over inheritance
  private Boolean isActive;
  private LocalDate moveInDate;
  private LocalDate moveOutDate;
  private String identifierDocumentNumber;
  private TypeIdentifierDocument identifierDocumentType;

  private Tenant(
      Id id,
      Id propertyId,
      Id userId,
      Boolean isActive,
      LocalDate moveInDate,
      LocalDate moveOutDate,
      String identifierDocumentNumber,
      TypeIdentifierDocument typeIdentifierDocument) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.propertyId = Objects.requireNonNull(propertyId, "propertyId must not be null");
    this.userId = Objects.requireNonNull(userId, "userId must not be null");
    this.isActive = Objects.requireNonNull(isActive, "isActive must not be null");
    this.moveInDate = Objects.requireNonNull(moveInDate, "moveInDate must not be null");
    this.moveOutDate = moveOutDate;
    this.identifierDocumentNumber =
        Objects.requireNonNull(
            identifierDocumentNumber, "identifierDocumentNumber must not be null");
    this.identifierDocumentType =
        Objects.requireNonNull(typeIdentifierDocument, "typeIdentifierDocument must not be null");
  }

  public static Tenant createTenant(
      Id propertyId,
      Id userId,
      Boolean isActive,
      LocalDate moveInDate,
      LocalDate moveOutDate,
      String identifierDocumentNumber,
      TypeIdentifierDocument typeIdentifierDocument) {
    return new Tenant(
        Id.generate(),
        propertyId,
        userId,
        isActive,
        moveInDate,
        moveOutDate,
        identifierDocumentNumber,
        typeIdentifierDocument);
  }

  public static Tenant reconstitute(
      Id id,
      Id propertyId,
      Id userId,
      Boolean isActive,
      LocalDate moveInDate,
      LocalDate moveOutDate,
      String identifierDocumentNumber,
      TypeIdentifierDocument typeIdentifierDocument) {
    return new Tenant(
        id,
        propertyId,
        userId,
        isActive,
        moveInDate,
        moveOutDate,
        identifierDocumentNumber,
        typeIdentifierDocument);
  }
}
