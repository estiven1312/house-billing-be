package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "tenants")
public record TenantDocument(
    @Id String id,
    String propertyId,
    String userId,
    Boolean active,
    LocalDate moveInDate,
    LocalDate moveOutDate,
    String identifierDocumentNumber,
    String identifierDocumentType) {}
