package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.LogoutCommand;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.use_case.LogoutUseCase;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class LogoutUseCaseImpl implements LogoutUseCase {

  private final AuthTokenPort authTokenPort;

  @Override
  public Mono<Void> execute(LogoutCommand command) {
    return authTokenPort.revoke(command.refreshToken());
  }
}
