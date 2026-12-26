package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.port.RandomLettersPort;

@Component
public class SecureRandomLettersAdapter implements RandomLettersPort {

  private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";

  private final SecureRandom random = new SecureRandom();

  @Override
  public String letters(int count) {
    var letters = new StringBuilder(count);
    for (int index = 0; index < count; index++) {
      letters.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return letters.toString();
  }
}
