package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** The reading is a string so its exact decimals survive JSON, e.g. {@code "4186.5"}. */
public record ReadingRequest(
    @NotBlank @Pattern(regexp = "\\d+(\\.\\d+)?", message = "must be a non-negative number")
        String reading) {}
