package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.BillItemCommand;
import pe.com.peruapps.house_bills_be.application.command.CreateBillCommand;
import pe.com.peruapps.house_bills_be.application.use_case.CreateBillUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import reactor.core.publisher.Mono;

/** Business rule: an admin creates bill templates only in the properties they administer. */
@Service
@RequiredArgsConstructor
public class CreateBillUseCaseImpl implements CreateBillUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final BillPort billPort;

  @Override
  public Mono<Bill> execute(CreateBillCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> administeredPropertyFinder.find(command.propertyId(), user.getId()))
        .map(
            property ->
                Bill.create(
                    property.getId(),
                    command.name(),
                    command.description(),
                    command.type(),
                    command.items().stream().map(this::newItem).toList()))
        .flatMap(billPort::save);
  }

  private BillItem newItem(BillItemCommand item) {
    return BillItem.create(
        item.description(), item.label(), item.chargeType(), item.feeMode(), item.feeAmount());
  }
}
