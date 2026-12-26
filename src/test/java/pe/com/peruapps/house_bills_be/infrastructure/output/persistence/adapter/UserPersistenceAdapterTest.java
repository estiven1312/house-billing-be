package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveUserRepository;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class UserPersistenceAdapterTest {

  @Mock private ReactiveUserRepository userRepository;

  @Test
  void deleteByIdRemovesTheStoredAccount() {
    // given
    var adapter = new UserPersistenceAdapter(userRepository, new UserDocumentMapper());
    when(userRepository.deleteById("user-1")).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(adapter.deleteById(new Id("user-1"))).verifyComplete();
    verify(userRepository).deleteById("user-1");
  }
}
