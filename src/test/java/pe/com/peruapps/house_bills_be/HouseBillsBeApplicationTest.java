package pe.com.peruapps.house_bills_be;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HouseBillsBeApplicationTest {

  /** Same simple name as devtools' exception, which is not on the test classpath. */
  private static final class SilentExitException extends RuntimeException {}

  @Test
  void aDevtoolsRestartIsNotAStartupFailure() {
    assertFalse(HouseBillsBeApplication.isStartupFailure(new SilentExitException()));
  }

  @Test
  void anyOtherErrorIsAStartupFailure() {
    assertTrue(HouseBillsBeApplication.isStartupFailure(new IllegalStateException("migration failed")));
  }
}
