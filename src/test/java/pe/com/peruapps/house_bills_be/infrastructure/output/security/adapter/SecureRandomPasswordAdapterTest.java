package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class SecureRandomPasswordAdapterTest {

  private final SecureRandomPasswordAdapter adapter = new SecureRandomPasswordAdapter();

  @Test
  void aPasswordIsLongReadableAndFitsWhatBcryptUses() {
    // when
    var password = adapter.generate();

    // then
    assertTrue(password.length() >= 16);
    assertTrue(password.getBytes(StandardCharsets.UTF_8).length <= 72);
    assertTrue(password.matches("[A-HJ-NP-Za-km-z2-9]+"), password);
  }

  @Test
  void everyCallGivesADifferentPassword() {
    // when / then
    assertNotEquals(adapter.generate(), adapter.generate());
    assertEquals(adapter.generate().length(), adapter.generate().length());
  }
}
