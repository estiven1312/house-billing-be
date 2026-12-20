package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class RefreshTokenTest {

  private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

  @Test
  void shouldBeActiveUntilSevenDaysAfterCreation() {
    // when
    var token = RefreshToken.create(Id.generate(), "digest", NOW);

    // then
    assertAll(
        () -> assertEquals(NOW.plus(RefreshToken.VALIDITY), token.getExpiresAt()),
        () -> assertTrue(token.isActiveAt(NOW)),
        () -> assertFalse(token.isActiveAt(NOW.plus(RefreshToken.VALIDITY))));
  }

  @Test
  void shouldBeInactiveOnceRevoked() {
    // given
    var token = RefreshToken.create(Id.generate(), "digest", NOW);

    // when
    token.revoke();

    // then
    assertAll(
        () -> assertTrue(token.isRevoked()),
        () -> assertFalse(token.isActiveAt(NOW)));
  }
}
