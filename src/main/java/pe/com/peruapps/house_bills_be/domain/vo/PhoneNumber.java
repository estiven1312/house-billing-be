package pe.com.peruapps.house_bills_be.domain.vo;

public record PhoneNumber(String value) {
  public static final String PHONE_REGEX = "^\\+?\\d{9,15}$";

  public PhoneNumber {
    if (value == null) throw new IllegalArgumentException("Phone number cannot be null");
    if (!value.matches(PHONE_REGEX))
      throw new IllegalArgumentException("Invalid phone number format");
  }
}
