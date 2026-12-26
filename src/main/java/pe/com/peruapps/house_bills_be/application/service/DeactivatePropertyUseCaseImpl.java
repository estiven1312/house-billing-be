package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.use_case.DeactivatePropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/** Business rule: a deactivated property opens no new billing periods. */
@Service
@RequiredArgsConstructor
public class DeactivatePropertyUseCaseImpl implements DeactivatePropertyUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final PropertyPort propertyPort;

  @Override
  public Mono<Property> execute(Id propertyId) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> administeredPropertyFinder.find(propertyId, user.getId()))
        .map(
            property -> {
              property.deactivate();
              return property;
            })
        .flatMap(propertyPort::save);
  }
}
