package pe.com.peruapps.house_bills_be.domain.vo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EmailTest {

  @Test
  void shouldNormalizeToTrimmedLowerCase() {
    // when
    var email = new Email("  Ana.Perez@Mail.COM ");

    // then
    assertEquals("ana.perez@mail.com", email.value());
  }

  @Test
  void shouldRejectInvalidFormat() {
    // when / then
    assertThrows(IllegalArgumentException.class, () -> new Email("not-an-email"));
  }
}
