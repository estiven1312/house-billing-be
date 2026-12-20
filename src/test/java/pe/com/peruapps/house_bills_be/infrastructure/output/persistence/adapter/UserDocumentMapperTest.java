package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;

class UserDocumentMapperTest {

  private final UserDocumentMapper mapper = new UserDocumentMapper();

  @Test
  void shouldKeepEveryFieldInARoundTrip() {
    // given
    var user =
        User.createUser(
            "Ana", "Perez", new Email("ana@mail.com"), "ana", new PhoneNumber("+51987654321"),
            "hash", Role.TENANT);
    user.block();

    // when
    var restored = mapper.toDomain(mapper.toDocument(user));

    // then
    assertAll(
        () -> assertEquals(user.getId(), restored.getId()),
        () -> assertEquals(user.getName(), restored.getName()),
        () -> assertEquals(user.getLastName(), restored.getLastName()),
        () -> assertEquals(user.getEmail(), restored.getEmail()),
        () -> assertEquals(user.getUserName(), restored.getUserName()),
        () -> assertEquals(user.getPhoneNumber(), restored.getPhoneNumber()),
        () -> assertEquals(user.getPasswordHash(), restored.getPasswordHash()),
        () -> assertEquals(user.getRole(), restored.getRole()),
        () -> assertEquals(user.getStatus(), restored.getStatus()));
  }
}
