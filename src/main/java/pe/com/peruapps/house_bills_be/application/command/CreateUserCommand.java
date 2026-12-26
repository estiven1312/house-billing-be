package pe.com.peruapps.house_bills_be.application.command;

import java.util.Optional;
import pe.com.peruapps.house_bills_be.domain.enums.Role;

/**
 * An empty {@code userName} means "generate one" (backlog feature 24); only the bootstrap admin
 * brings its own, from configuration.
 */
public record CreateUserCommand(
    String name,
    String lastName,
    String email,
    Optional<String> userName,
    String phoneNumber,
    String password,
    Role role) {

  @Override
  public String toString() {
    return "CreateUserCommand[email=" + email + ", role=" + role + ", password=****]";
  }
}
