package pe.com.peruapps.house_bills_be.application.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.domain.port.RandomLettersPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class UsernameAssignerTest {

  @Mock private UserPort userPort;
  @Mock private RandomLettersPort randomLettersPort;

  private UsernameAssigner assigner;

  @BeforeEach
  void setUp() {
    assigner = new UsernameAssigner(new UsernameRules(), userPort, randomLettersPort);
  }

  @Test
  void aFreeUsernameIsUsedAsIs() {
    // given
    when(userPort.existsByUserName("jperez-ab12")).thenReturn(Mono.just(false));

    // when / then
    StepVerifier.create(assigner.assign("Juan", "Perez", Optional.of(new Id("ab12-x"))))
        .expectNext("jperez-ab12")
        .verifyComplete();
    verify(randomLettersPort, never()).letters(4);
  }

  @Test
  void aTakenUsernameGetsTheNextFreeNumber() {
    // given
    when(userPort.existsByUserName("jperez-ab12")).thenReturn(Mono.just(true));
    when(userPort.existsByUserName("jperez-ab12-2")).thenReturn(Mono.just(true));
    when(userPort.existsByUserName("jperez-ab12-3")).thenReturn(Mono.just(false));

    // when / then
    StepVerifier.create(assigner.assign("Juan", "Perez", Optional.of(new Id("ab12-x"))))
        .expectNext("jperez-ab12-3")
        .verifyComplete();
  }

  @Test
  void anAccountWithoutAPropertyGetsFourRandomLetters() {
    // given
    when(randomLettersPort.letters(4)).thenReturn("qx7k");
    when(userPort.existsByUserName(anyString())).thenReturn(Mono.just(false));

    // when / then
    StepVerifier.create(assigner.assign("Maria", "Lopez", Optional.empty()))
        .expectNext("mlopez-qx7k")
        .verifyComplete();
  }
}
