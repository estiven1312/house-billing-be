package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.support.PropertiesLoaderSupport;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.CreateBillCommand;
import pe.com.peruapps.house_bills_be.application.use_case.CreateBillUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
@Service
public class CreateBillUseCaseImpl implements CreateBillUseCase {

  private final CurrentUserPort currentUserPort;
  private final PropertyPort propertyPort;
  private final BillPort billPort;
  private final PropertiesLoaderSupport propertiesLoaderSupport;

  @Override
  public Mono<Bill> execute(CreateBillCommand command) {
    Mono<User> currentUser = currentUserPort.getFromContext();
    Mono<Property> propertyMono = propertyPort.findById(command.propertyId());
    return Mono.zip(currentUser, propertyMono)
        .flatMap(
            tuple -> {
              var user = tuple.getT1();
              var property = tuple.getT2();
              if (!user.getId().equals(property.getAdminId()))
                return Mono.error(
                    new IllegalArgumentException(
                        "Cannot create a bill in a property that you are not responsible"));
              Bill bill =
                  Bill.create(
                      property.getId(),
                      command.name(),
                      command.description(),
                      command.type(),
                      command.items().stream()
                          .map(
                              c ->
                                  BillItem.create(
                                      c.description(),
                                      c.label(),
                                      c.chargeType(),
                                      c.feeMode(),
                                      c.feeAmount()))
                          .toList());
              return billPort.save(bill);
            });
  }
}
