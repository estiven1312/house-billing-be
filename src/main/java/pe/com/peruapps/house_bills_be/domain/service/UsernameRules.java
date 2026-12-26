package pe.com.peruapps.house_bills_be.domain.service;

import java.text.Normalizer;
import java.util.Locale;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/**
 * Business rule for generated usernames: the first letter of the first name, the last name, a
 * dash and 4 letters (of the property id for a tenant, random otherwise), lowercase, with accents
 * removed and only {@code a-z} and {@code 0-9} kept, e.g. {@code jperez-ab12}. A taken username
 * gets a number: {@code jperez-ab12-2}.
 */
public class UsernameRules {

  public static final int LETTERS = 4;

  public String forProperty(String name, String lastName, Id propertyId) {
    return withLetters(name, lastName, propertyId.value());
  }

  public String withLetters(String name, String lastName, String letters) {
    String initial = clean(name);
    return (initial.isEmpty() ? "" : initial.substring(0, 1))
        + clean(lastName)
        + "-"
        + firstLetters(letters);
  }

  /** The {@code attempt}-th candidate: the base itself first, then {@code base-2}, {@code base-3}… */
  public String candidate(String base, int attempt) {
    return attempt <= 1 ? base : base + "-" + attempt;
  }

  /** Usernames are stored and compared in lowercase. */
  public String normalize(String userName) {
    return userName.strip().toLowerCase(Locale.ROOT);
  }

  private String firstLetters(String letters) {
    String cleaned = clean(letters);
    return cleaned.substring(0, Math.min(LETTERS, cleaned.length()));
  }

  private String clean(String text) {
    if (text == null) return "";
    return Normalizer.normalize(text, Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT)
        .replaceAll("[^a-z0-9]", "");
  }
}
