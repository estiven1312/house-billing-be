package pe.com.peruapps.house_bills_be.application.service;

import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;

final class UserFixtures {

  static final String EMAIL = "ana@mail.com";
  static final String PASSWORD = "secret-password";
  static final String PASSWORD_HASH = "hashed-password";

  private UserFixtures() {}

  static User tenant() {
    return user(Role.TENANT);
  }

  static User admin() {
    return user(Role.ADMIN);
  }

  private static User user(Role role) {
    return User.createUser(
        "Ana", "Perez", new Email(EMAIL), "ana", new PhoneNumber("+51987654321"), PASSWORD_HASH,
        role);
  }
}
