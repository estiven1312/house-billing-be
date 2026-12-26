package pe.com.peruapps.house_bills_be.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AuthSecurityPropertiesTest {

  private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

  static Stream<Arguments> invalidFailureWindows() {
    return Stream.of(
        Arguments.of((Duration) null),
        Arguments.of(Duration.ZERO),
        Arguments.of(Duration.ofMinutes(-1)));
  }

  @ParameterizedTest
  @MethodSource("invalidFailureWindows")
  void shouldRejectAFailureWindowThatIsNotPositive(Duration failureWindow) {
    // given an invalid failure window

    // when
    var error =
        assertThrows(
            IllegalArgumentException.class,
            () -> new AuthSecurityProperties.Login(5, LOCK_DURATION, failureWindow));

    // then
    assertEquals("security.login.failure-window must be positive", error.getMessage());
  }

  @Test
  void shouldKeepRejectingANonPositiveMaximumOfFailedAttempts() {
    // given
    var failureWindow = Duration.ofMinutes(15);

    // when
    var error =
        assertThrows(
            IllegalArgumentException.class,
            () -> new AuthSecurityProperties.Login(0, LOCK_DURATION, failureWindow));

    // then
    assertEquals("security.login.max-failed-attempts must be positive", error.getMessage());
  }
}
