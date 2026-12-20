package pe.com.peruapps.house_bills_be.application.service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.LogoutCommand;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class LogoutUseCaseImplTest {

  @Mock private AuthTokenPort authTokenPort;
  @InjectMocks private LogoutUseCaseImpl logoutUseCase;

  @Test
  void shouldRevokeRefreshToken() {
    // given
    when(authTokenPort.revoke("refresh")).thenReturn(Mono.empty());

    // when
    var result = logoutUseCase.execute(new LogoutCommand("refresh"));

    // then
    StepVerifier.create(result).verifyComplete();
    verify(authTokenPort).revoke("refresh");
  }
}
