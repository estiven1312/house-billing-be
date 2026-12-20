package pe.com.peruapps.house_bills_be.domain.port;

/** Generates random opaque tokens and the digest under which they are stored. */
public interface OpaqueTokenPort {
  String generate();

  String digest(String token);
}
