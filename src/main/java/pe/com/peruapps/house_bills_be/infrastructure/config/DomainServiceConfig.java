package pe.com.peruapps.house_bills_be.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;

/** Domain services are plain Java; Spring builds them here. */
@Configuration
public class DomainServiceConfig {

  @Bean
  public UsernameRules usernameRules() {
    return new UsernameRules();
  }
}
