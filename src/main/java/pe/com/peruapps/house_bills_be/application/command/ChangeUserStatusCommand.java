package pe.com.peruapps.house_bills_be.application.command;

import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

public record ChangeUserStatusCommand(Id userId, UserStatus status) {}
