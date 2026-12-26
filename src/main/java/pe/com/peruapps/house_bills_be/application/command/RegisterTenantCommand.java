package pe.com.peruapps.house_bills_be.application.command;

import java.time.LocalDate;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/** The role, username and password of the new account are decided by the use case, never sent. */
public record RegisterTenantCommand(
    Id propertyId,
    String name,
    String lastName,
    String email,
    String phoneNumber,
    TypeIdentifierDocument documentType,
    String documentNumber,
    LocalDate moveInDate,
    LocalDate moveOutDate) {}
