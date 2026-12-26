package pe.com.peruapps.house_bills_be.domain.port;

/** Unpredictable lowercase letters and digits ({@code a-z0-9}). */
public interface RandomLettersPort {
  String letters(int count);
}
