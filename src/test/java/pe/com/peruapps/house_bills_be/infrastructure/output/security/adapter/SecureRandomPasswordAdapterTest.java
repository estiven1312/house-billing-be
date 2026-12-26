package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class SecureRandomPasswordAdapterTest {

  /** Letters and digits without the look-alikes 0, O, 1, l and I. */
  private static final Pattern READABLE_ALPHABET = Pattern.compile("[A-HJ-NP-Za-km-z2-9]+");

  private final SecureRandomPasswordAdapter adapter = new SecureRandomPasswordAdapter();

  @Test
  void aPasswordIsLongReadableAndFitsWhatBcryptUses() {
    // when
    var generated = adapter.generate();

    // then
    assertTrue(generated.length() >= 16);
    assertTrue(generated.getBytes(StandardCharsets.UTF_8).length <= 72);
    assertTrue(READABLE_ALPHABET.matcher(generated).matches());
  }

  @Test
  void everyCallGivesADifferentPassword() {
    // when / then
    assertNotEquals(adapter.generate(), adapter.generate());
    assertEquals(adapter.generate().length(), adapter.generate().length());
  }
}
