package pe.com.peruapps.house_bills_be.domain.vo;

public record Email(String value) {
  public static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

  public Email {
    if (value == null) throw new IllegalArgumentException("Email cannot be null");
    if (!value.matches(EMAIL_REGEX)) throw new IllegalArgumentException("Invalid email format");
  }
}
