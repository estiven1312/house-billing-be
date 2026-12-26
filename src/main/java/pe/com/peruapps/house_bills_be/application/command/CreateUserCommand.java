package pe.com.peruapps.house_bills_be.application.command;

import java.util.Optional;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/**
 * An empty {@code userName} means "generate one" (backlog feature 24); only the bootstrap admin
 * brings its own, from configuration. A present {@code propertyId} takes the generated username's
 * letters from that property (a tenant registration, feature 22); empty means random letters.
 */
public record CreateUserCommand(
    String name,
    String lastName,
    String email,
    Optional<String> userName,
    String phoneNumber,
    String password,
    Role role,
    Optional<Id> propertyId) {

  @Override
  public String toString() {
    return "CreateUserCommand[email=" + email + ", role=" + role + ", password=****]";
  }
}
