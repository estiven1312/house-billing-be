package pe.com.peruapps.house_bills_be.application.service;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.use_case.DeletePropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/** Business rule: deleting a property is a soft delete; nothing it owns is erased. */
@Service
@RequiredArgsConstructor
public class DeletePropertyUseCaseImpl implements DeletePropertyUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final PropertyPort propertyPort;
  private final Clock clock;

  @Override
  public Mono<Void> execute(Id propertyId) {
    return currentUserPort
        .getFromContext()
        .flatMap(
            user ->
                administeredPropertyFinder
                    .find(propertyId, user.getId())
                    .map(
                        property -> {
                          property.delete(user.getId(), clock.instant());
                          return property;
                        }))
        .flatMap(propertyPort::save)
        .then();
  }
}
