package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.use_case.GetPropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/** One property of the current admin, also when it is soft-deleted (its history is readable). */
@Service
@RequiredArgsConstructor
public class GetPropertyUseCaseImpl implements GetPropertyUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;

  @Override
  public Mono<Property> execute(Id propertyId) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> administeredPropertyFinder.findReadable(propertyId, user.getId()));
  }
}
