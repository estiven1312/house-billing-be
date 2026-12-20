package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Mono;

@Component
public class PasswordHasherSecurityAdapter implements PasswordHasherPort {

  @Override
  public Mono<String> hash(String rawPassword) {
    return Mono.error(new NotImplementedException("PasswordHasherPort.hash"));
  }

  @Override
  public Mono<Boolean> matches(String rawPassword, String passwordHash) {
    return Mono.error(new NotImplementedException("PasswordHasherPort.matches"));
  }
}
