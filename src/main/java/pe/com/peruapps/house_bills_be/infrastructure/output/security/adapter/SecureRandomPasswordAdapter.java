package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.port.PasswordGeneratorPort;

/** Letters and digits without the look-alikes ({@code 0 O 1 l I}), so it can be read and typed. */
@Component
public class SecureRandomPasswordAdapter implements PasswordGeneratorPort {

  private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
  private static final int LENGTH = 20;

  private final SecureRandom random = new SecureRandom();

  @Override
  public String generate() {
    var password = new StringBuilder(LENGTH);
    for (int index = 0; index < LENGTH; index++) {
      password.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return password.toString();
  }
}
