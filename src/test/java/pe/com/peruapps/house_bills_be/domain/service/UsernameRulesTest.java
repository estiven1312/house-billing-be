package pe.com.peruapps.house_bills_be.domain.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class UsernameRulesTest {

  private final UsernameRules rules = new UsernameRules();

  @Test
  void aTenantUsernameUsesTheInitialTheLastNameAndLettersOfThePropertyId() {
    assertEquals("jperez-ab12", rules.forProperty("Juan", "Pérez", new Id("AB12-cd34-ef56")));
  }

  @Test
  void accentsSpacesAndSymbolsAreLeftOut() {
    assertAll(
        () -> assertEquals("mlopezgarcia-qx7k", rules.withLetters("María", "López García", "qx7k")),
        () -> assertEquals("aobrien-0a1b", rules.withLetters("Ána", "O'Brien", "0A1B")),
        () -> assertEquals("nnunez-zz99", rules.withLetters("Ñandú", "Núñez", "zz99")));
  }

  @Test
  void aTakenUsernameGetsANumber() {
    assertAll(
        () -> assertEquals("jperez-ab12", rules.candidate("jperez-ab12", 1)),
        () -> assertEquals("jperez-ab12-2", rules.candidate("jperez-ab12", 2)),
        () -> assertEquals("jperez-ab12-10", rules.candidate("jperez-ab12", 10)));
  }

  @Test
  void aStoredUsernameIsComparedInLowercase() {
    assertEquals("jperez", rules.normalize("  JPerez "));
  }
}
