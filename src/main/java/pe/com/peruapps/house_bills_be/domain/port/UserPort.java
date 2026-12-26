package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

public interface UserPort {
  Mono<User> save(User user);

  Mono<User> findById(Id id);

  Mono<User> findByEmail(Email email);

  Mono<Boolean> existsByEmail(Email email);

  /** {@code userName} must already be lowercase (see {@code UsernameRules.normalize}). */
  Mono<Boolean> existsByUserName(String userName);

  Mono<User> findByUserName(String userName);

  Mono<Boolean> existsByRole(Role role);

  /** Removes an account; used to undo an account whose tenant could not be saved. */
  Mono<Void> deleteById(Id id);
}
