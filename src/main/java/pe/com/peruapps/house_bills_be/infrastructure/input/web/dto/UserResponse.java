package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;

public record UserResponse(
    String id,
    String name,
    String lastName,
    String email,
    String userName,
    String phoneNumber,
    Role role,
    UserStatus status) {}
