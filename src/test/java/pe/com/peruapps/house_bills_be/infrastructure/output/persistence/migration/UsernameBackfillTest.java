package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration.UsernameBackfill.StoredUser;

class UsernameBackfillTest {

  private final UsernameBackfill backfill = new UsernameBackfill(new UsernameRules());

  @Test
  void aUniqueUsernameIsOnlyLowercased() {
    var changes = backfill.changes(List.of(new StoredUser("u1", "Juan", "Perez", "JPerez")));
    assertEquals(Map.of("u1", "jperez"), changes);
  }

  @Test
  void aGeneratedUsernameNeverTakesOneAnotherUserKeeps() {
    // given: a kept MLopez-AB12, and a user without username whose id letters give the same form
    var users = List.of(
        new StoredUser("ab12cdef", "Maria", "Lopez", null),
        new StoredUser("zz01", "Mario", "Lopez", "MLopez-AB12"));

    // when
    var changes = backfill.changes(users);

    // then
    assertAll(
        () -> assertEquals("mlopez-ab12", changes.get("zz01")),
        () -> assertEquals("mlopez-ab12-2", changes.get("ab12cdef")));
  }

  @Test
  void anAlreadyValidUsernameIsNotChanged() {
    assertEquals(Map.of(), backfill.changes(List.of(new StoredUser("u1", "Juan", "Perez", "jperez"))));
  }

  @Test
  void aMissingUsernameGetsTheGeneratedFormWithLettersOfTheUserId() {
    var changes = backfill.changes(List.of(new StoredUser("ab12-x", "Maria", "Lopez", null)));
    assertEquals(Map.of("ab12-x", "mlopez-ab12"), changes);
  }

  @Test
  void theFirstOwnerByIdKeepsADuplicatedUsernameAndTheOthersAreRenamed() {
    // given: the same name in different case for two users
    var users = List.of(
        new StoredUser("zz99", "Ana", "Diaz", "adiaz"),
        new StoredUser("aa11", "Ana", "Diaz", "ADiaz"));

    // when
    var changes = backfill.changes(users);

    // then: aa11 sorts first, keeps it (lowercased); zz99 gets the generated form
    assertAll(
        () -> assertEquals("adiaz", changes.get("aa11")),
        () -> assertEquals("adiaz-zz99", changes.get("zz99")));
  }

  @Test
  void aGeneratedUsernameNeverTakesOneThatAnotherUserAlreadyHas() {
    // given: u2 already owns the name u1 would get
    var users = List.of(
        new StoredUser("ab12", "Juan", "Perez", ""),
        new StoredUser("cd34", "Other", "Person", "jperez-ab12"));

    // when / then
    assertEquals(Map.of("ab12", "jperez-ab12-2"), backfill.changes(users));
  }
}
