package pe.com.peruapps.house_bills_be.application.command;

import pe.com.peruapps.house_bills_be.domain.vo.Id;

public record CreatePropertyCommand(String name, String address, String description, Id adminId, String photoId) {}
