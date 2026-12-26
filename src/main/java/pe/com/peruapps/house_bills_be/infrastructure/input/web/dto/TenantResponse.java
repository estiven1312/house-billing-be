package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import java.time.LocalDate;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;

public record TenantResponse(
    String id,
    String propertyId,
    String userId,
    String userName,
    String name,
    String lastName,
    String email,
    String phoneNumber,
    TypeIdentifierDocument documentType,
    String documentNumber,
    LocalDate moveInDate,
    LocalDate moveOutDate,
    boolean active) {}
