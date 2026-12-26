package pe.com.peruapps.house_bills_be.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableScheduling
public class BillingConfig {

  /** Business clock: billing periods follow the property's local calendar, not the server's. */
  @Bean
  public Clock clock(@Value("${billing.zone}") String zone) {
    return Clock.system(ZoneId.of(zone));
  }
}
