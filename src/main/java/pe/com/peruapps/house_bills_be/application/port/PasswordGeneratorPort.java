package pe.com.peruapps.house_bills_be.application.port;

/**
 * Generates the one-time password of an account created for someone else (a registered tenant).
 * Implementations must be unpredictable, at least 16 characters long and fit the 72 bytes BCrypt
 * uses.
 */
public interface PasswordGeneratorPort {
  String generate();
}
