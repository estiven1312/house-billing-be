package pe.com.peruapps.house_bills_be.application.command;

import pe.com.peruapps.house_bills_be.domain.enums.Role;

public record CreateUserCommand(
    String name,
    String lastName,
    String email,
    String userName,
    String phoneNumber,
    String password,
    Role role) {
  @Override
  public String toString() {
    return "CreateUserCommand[email=" + email + ", role=" + role + ", password=****]";
  }
}
