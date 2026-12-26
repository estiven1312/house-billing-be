package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import pe.com.peruapps.house_bills_be.application.command.CreatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.use_case.CreatePropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
public class CreatePropertyUseCaseImpl implements CreatePropertyUseCase {

  private final PropertyPort propertyPort;
  private final CurrentUserPort currentUserPort;

  @Override
  public Mono<Property> execute(CreatePropertyCommand command) {
    return currentUserPort
        .getFromContext()
        .map(
            u ->
                Property.create(
                    command.name(),
                    command.address(),
                    command.description(),
                    u.getId(),
                    command.photoId()))
        .flatMap(propertyPort::save);
  }
}
