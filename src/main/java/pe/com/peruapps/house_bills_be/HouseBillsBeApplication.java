package pe.com.peruapps.house_bills_be;

import io.flamingock.api.annotations.EnableFlamingock;
import io.flamingock.api.annotations.Stage;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableFlamingock(
    stages =
        @Stage(
            name = "database",
            location = "pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration"))
public class HouseBillsBeApplication {

  /**
   * A failed startup (e.g. a failed migration) must end the process: non-daemon threads started
   * before the failure would otherwise keep the JVM alive.
   */
  public static void main(String[] args) {
    try {
      SpringApplication.run(HouseBillsBeApplication.class, args);
    } catch (RuntimeException error) {
      if (!isStartupFailure(error)) {
        throw error;
      }
      System.exit(1);
    }
  }

  /**
   * Devtools restarts the application by throwing its {@code SilentExitException} from the main
   * thread; that must reach devtools instead of ending the process. Matched by name because
   * devtools is a development-only dependency.
   */
  static boolean isStartupFailure(RuntimeException error) {
    return !error.getClass().getSimpleName().equals("SilentExitException");
  }
}
