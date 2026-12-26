package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.UpdatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.use_case.UpdatePropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import reactor.core.publisher.Mono;

/** Business rule: an admin edits only their own, not deleted properties. */
@Service
@RequiredArgsConstructor
public class UpdatePropertyUseCaseImpl implements UpdatePropertyUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final PropertyPort propertyPort;

  @Override
  public Mono<Property> execute(UpdatePropertyCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> administeredPropertyFinder.find(command.propertyId(), user.getId()))
        .map(
            property -> {
              property.update(command.name(), command.address(), command.description());
              return property;
            })
        .flatMap(propertyPort::save);
  }
}
