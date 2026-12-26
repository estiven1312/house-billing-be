package pe.com.peruapps.house_bills_be.domain.vo;

import java.util.Locale;

/** E-mail address, normalized to trimmed lower case so the same address is never stored twice. */
public record Email(String value) {
  public static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

  public Email {
    if (value == null) throw new IllegalArgumentException("Email cannot be null");
    value = value.trim().toLowerCase(Locale.ROOT);
    if (!value.matches(EMAIL_REGEX)) throw new IllegalArgumentException("Invalid email format");
  }
}
