package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

public record PropertyResponse(
    String id,
    String name,
    String address,
    String description,
    String adminId,
    boolean active,
    boolean deleted) {}
