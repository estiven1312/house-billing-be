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

  Mono<Boolean> existsByRole(Role role);
}
