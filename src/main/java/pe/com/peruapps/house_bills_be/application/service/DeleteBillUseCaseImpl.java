package pe.com.peruapps.house_bills_be.application.service;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.use_case.DeleteBillUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * Business rule: deleting a template is a soft delete. Its billing periods, open ones included,
 * stay as they are; only new periods stop being opened.
 */
@Service
@RequiredArgsConstructor
public class DeleteBillUseCaseImpl implements DeleteBillUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final BillPort billPort;
  private final Clock clock;

  @Override
  public Mono<Void> execute(Id propertyId, Id billId) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> delete(propertyId, billId, user))
        .flatMap(billPort::save)
        .then();
  }

  private Mono<Bill> delete(Id propertyId, Id billId, User user) {
    return administeredPropertyFinder
        .find(propertyId, user.getId())
        .flatMap(property -> billPort.findById(billId))
        .filter(bill -> bill.getPropertyId().equals(propertyId))
        .switchIfEmpty(Mono.error(BillNotFoundException::new))
        .doOnNext(bill -> bill.delete(user.getId(), clock.instant()));
  }
}
