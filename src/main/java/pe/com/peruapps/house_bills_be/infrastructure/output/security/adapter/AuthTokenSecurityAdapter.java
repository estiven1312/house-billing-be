package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Mono;

@Component
public class AuthTokenSecurityAdapter implements AuthTokenPort {

  @Override
  public Mono<AuthTokens> issue(User user) {
    return Mono.error(new NotImplementedException("AuthTokenPort.issue"));
  }

  @Override
  public Mono<Id> consume(String refreshToken) {
    return Mono.error(new NotImplementedException("AuthTokenPort.consume"));
  }

  @Override
  public Mono<Void> revoke(String refreshToken) {
    return Mono.error(new NotImplementedException("AuthTokenPort.revoke"));
  }

  @Override
  public Mono<Void> revokeAll(Id userId) {
    return Mono.error(new NotImplementedException("AuthTokenPort.revokeAll"));
  }
}
