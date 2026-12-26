package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

/** The required name and address are business rules: they answer with the domain's message. */
public record PropertyRequest(String name, String address, String description) {}
