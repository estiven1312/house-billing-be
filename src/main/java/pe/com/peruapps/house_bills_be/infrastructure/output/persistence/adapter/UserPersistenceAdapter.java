package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.exception.UserAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveUserRepository;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserPort {

  private final ReactiveUserRepository userRepository;
  private final UserDocumentMapper userDocumentMapper;

  /** The unique email index turns a concurrent duplicate into {@link UserAlreadyExistsException}. */
  @Override
  public Mono<User> save(User user) {
    return userRepository
        .save(userDocumentMapper.toDocument(user))
        .map(userDocumentMapper::toDomain)
        .onErrorMap(DuplicateKeyException.class, error -> new UserAlreadyExistsException());
  }

  @Override
  public Mono<User> findById(Id id) {
    return userRepository.findById(id.value()).map(userDocumentMapper::toDomain);
  }

  @Override
  public Mono<User> findByEmail(Email email) {
    return userRepository.findByEmail(email.value()).map(userDocumentMapper::toDomain);
  }

  @Override
  public Mono<Boolean> existsByUserName(String userName) {
    return userRepository.existsByUserName(userName);
  }

  @Override
  public Mono<User> findByUserName(String userName) {
    return userRepository.findByUserName(userName).map(userDocumentMapper::toDomain);
  }

  @Override
  public Mono<Boolean> existsByEmail(Email email) {
    return userRepository.existsByEmail(email.value());
  }

  @Override
  public Mono<Boolean> existsByRole(Role role) {
    return userRepository.existsByRole(role.name());
  }

  @Override
  public Mono<Void> deleteById(Id id) {
    return userRepository.deleteById(id.value());
  }
}
