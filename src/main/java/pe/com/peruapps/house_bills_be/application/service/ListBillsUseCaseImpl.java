package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.use_case.ListBillsUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;

@Service
@RequiredArgsConstructor
public class ListBillsUseCaseImpl implements ListBillsUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final BillPort billPort;

  @Override
  public Flux<Bill> execute(Id propertyId, boolean includeDeleted) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> administeredPropertyFinder.find(propertyId, user.getId()))
        .flatMapMany(property -> billPort.searchByPropertyId(property.getId(), includeDeleted));
  }
}
