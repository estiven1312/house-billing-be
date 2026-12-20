package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Mono;

@Component
public class UserPersistenceAdapter implements UserPort {

  @Override
  public Mono<User> save(User user) {
    return Mono.error(new NotImplementedException("UserPort.save"));
  }

  @Override
  public Mono<User> findById(Id id) {
    return Mono.error(new NotImplementedException("UserPort.findById"));
  }

  @Override
  public Mono<User> findByEmail(Email email) {
    return Mono.error(new NotImplementedException("UserPort.findByEmail"));
  }

  @Override
  public Mono<Boolean> existsByEmail(Email email) {
    return Mono.error(new NotImplementedException("UserPort.existsByEmail"));
  }

  @Override
  public Mono<Boolean> existsByRole(Role role) {
    return Mono.error(new NotImplementedException("UserPort.existsByRole"));
  }
}
