package pe.com.peruapps.house_bills_be.application.command;

import java.time.LocalDate;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

public record UpdateTenantCommand(
    Id propertyId,
    Id tenantId,
    TypeIdentifierDocument documentType,
    String documentNumber,
    LocalDate moveInDate,
    LocalDate moveOutDate) {}
