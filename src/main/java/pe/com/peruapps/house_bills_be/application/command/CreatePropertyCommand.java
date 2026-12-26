package pe.com.peruapps.house_bills_be.application.command;

/** The current user becomes the admin; the photo comes with file storage (feature 17). */
public record CreatePropertyCommand(String name, String address, String description) {}
