package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.port.LoginAttemptPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Mono;

@Component
public class LoginAttemptSecurityAdapter implements LoginAttemptPort {

  @Override
  public Mono<Void> ensureNotLocked(Id userId) {
    return Mono.error(new NotImplementedException("LoginAttemptPort.ensureNotLocked"));
  }

  @Override
  public Mono<Void> registerFailure(Id userId) {
    return Mono.error(new NotImplementedException("LoginAttemptPort.registerFailure"));
  }

  @Override
  public Mono<Void> reset(Id userId) {
    return Mono.error(new NotImplementedException("LoginAttemptPort.reset"));
  }
}
