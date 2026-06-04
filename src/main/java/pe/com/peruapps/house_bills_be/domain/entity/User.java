package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;

import java.util.Objects;

@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class User {
  @EqualsAndHashCode.Include private Id id;

  private String name;

  private String lastName;

  private Email email;

  private String userName;

  private PhoneNumber phoneNumber;

  private String password;

  private Role rol;

  private User(
      Id id,
      String name,
      String lastName,
      Email email,
      String userName,
      PhoneNumber phoneNumber,
      String password,
      Role rol) {
    this.id = id;
    setName(name);
    setLastName(lastName);
    setEmail(email);
    setPhoneNumber(phoneNumber);
    this.userName = Objects.requireNonNull(userName, "Username cannot be null");
    this.password = Objects.requireNonNull(password, "Password cannot be null");
    this.rol = Objects.requireNonNull(rol, "Role cannot be null");
  }

  public static User createUser(
      String name,
      String lastName,
      Email email,
      String userName,
      PhoneNumber phoneNumber,
      String password,
      Role rol) {
    return new User(Id.generate(), name, lastName, email, userName, phoneNumber, password, rol);
  }

  public static User reconstituteUser(
      Id id,
      String name,
      String lastName,
      Email email,
      String userName,
      PhoneNumber phoneNumber,
      String password,
      Role rol) {
    return new User(id, name, lastName, email, userName, phoneNumber, password, rol);
  }

  private void setName(String name) {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Name cannot be null or blank");
    }
    this.name = name;
  }

  private void setLastName(String lastName) {
    if (lastName == null || lastName.isBlank()) {
      throw new IllegalArgumentException("Last name cannot be null or blank");
    }
    this.lastName = lastName;
  }

  private void setEmail(Email email) {
    Objects.requireNonNull(email, "Email cannot be null");
    this.email = email;
  }

  private void setPhoneNumber(PhoneNumber phoneNumber) {
    if (phoneNumber == null) {
      throw new IllegalArgumentException("Phone number cannot be null or blank");
    }
    this.phoneNumber = phoneNumber;
  }
}
