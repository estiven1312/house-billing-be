package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;

public record UpdateTenantRequest(
    @NotNull TypeIdentifierDocument documentType,
    @NotBlank String documentNumber,
    @NotNull LocalDate moveInDate,
    LocalDate moveOutDate) {}
