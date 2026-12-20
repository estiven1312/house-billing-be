package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Mono;

@Component
public class CurrentUserSecurityAdapter implements CurrentUserPort {

  @Override
  public Mono<User> getFromContext() {
    return Mono.error(new NotImplementedException("CurrentUserPort.getFromContext"));
  }
}
