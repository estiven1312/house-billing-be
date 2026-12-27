package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.use_case.GetBillUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * A template is found only through a property the current admin administers, also when it is
 * soft-deleted (its history is readable).
 */
@Service
@RequiredArgsConstructor
public class GetBillUseCaseImpl implements GetBillUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final BillPort billPort;

  @Override
  public Mono<Bill> execute(Id propertyId, Id billId) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> administeredPropertyFinder.find(propertyId, user.getId()))
        .flatMap(property -> billPort.findById(billId))
        .filter(bill -> bill.getPropertyId().equals(propertyId))
        .switchIfEmpty(Mono.error(BillNotFoundException::new));
  }
}
