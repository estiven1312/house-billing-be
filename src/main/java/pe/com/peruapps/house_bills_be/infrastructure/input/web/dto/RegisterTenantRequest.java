package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;

/**
 * The role, user id, username and password are not part of the request: the backend creates the
 * TENANT account and generates both (backlog feature 22).
 */
public record RegisterTenantRequest(
    @NotBlank String name,
    @NotBlank String lastName,
    @NotBlank String email,
    @NotBlank String phoneNumber,
    @NotNull TypeIdentifierDocument documentType,
    @NotBlank String documentNumber,
    @NotNull LocalDate moveInDate,
    LocalDate moveOutDate) {}
