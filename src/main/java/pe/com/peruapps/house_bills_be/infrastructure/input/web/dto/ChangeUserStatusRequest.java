package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.NotNull;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;

public record ChangeUserStatusRequest(@NotNull UserStatus status) {}
