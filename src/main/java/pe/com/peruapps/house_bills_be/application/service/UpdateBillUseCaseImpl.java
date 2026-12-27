package pe.com.peruapps.house_bills_be.application.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.BillItemCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdateBillCommand;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateBillResult;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateBillUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Business rules: an admin edits a not deleted template of a property they administer. Periods opened
 * afterwards use the new content. A COMPLETED period never changes; the bill's other periods take
 * the new items only when the admin asks for it, and their tenants' fee items follow.
 */
@Service
@RequiredArgsConstructor
public class UpdateBillUseCaseImpl implements UpdateBillUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final BillPort billPort;
  private final BillMonthlyPort billMonthlyPort;
  private final TenantBillMonthlyPort tenantBillMonthlyPort;

  @Override
  public Mono<UpdateBillResult> execute(UpdateBillCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> administeredPropertyFinder.find(command.propertyId(), user.getId()))
        .flatMap(property -> billPort.findById(command.billId()))
        .filter(bill -> bill.getPropertyId().equals(command.propertyId()))
        .filter(bill -> !bill.isDeleted())
        .switchIfEmpty(Mono.error(BillNotFoundException::new))
        .map(bill -> edit(bill, command))
        .flatMap(billPort::save)
        .flatMap(
            saved ->
                applyToOpenPeriods(saved, command.applyToOpenPeriods())
                    .collectList()
                    .map(periods -> new UpdateBillResult(saved, periods)));
  }

  private Bill edit(Bill bill, UpdateBillCommand command) {
    Set<Id> currentItemIds =
        bill.getStructureOfItems().stream().map(BillItem::getId).collect(Collectors.toSet());
    List<BillItem> items =
        command.items().stream().map(item -> toItem(item, currentItemIds)).toList();
    bill.update(command.name(), command.description(), command.type(), items);
    return bill;
  }

  /** An id that is not an item of this bill is never reused: the item is new. */
  private BillItem toItem(BillItemCommand item, Set<Id> currentItemIds) {
    return item.id()
        .filter(currentItemIds::contains)
        .map(
            id ->
                BillItem.reconstitute(
                    id,
                    item.description(),
                    item.label(),
                    item.chargeType(),
                    item.feeMode(),
                    item.feeAmount()))
        .orElseGet(
            () ->
                BillItem.create(
                    item.description(),
                    item.label(),
                    item.chargeType(),
                    item.feeMode(),
                    item.feeAmount()));
  }

  private Flux<BillMonthly> applyToOpenPeriods(Bill bill, boolean requested) {
    if (!requested) {
      return Flux.empty();
    }
    return billMonthlyPort
        .findByBillId(bill.getId())
        .filter(period -> !period.isClosed())
        .concatMap(period -> applyTo(period, bill));
  }

  private Mono<BillMonthly> applyTo(BillMonthly period, Bill bill) {
    period.replaceItems(bill.getStructureOfItems());
    return billMonthlyPort
        .save(period)
        .flatMap(
            saved ->
                tenantBillMonthlyPort
                    .findByBillMonthlyId(saved.getId())
                    .concatMap(
                        tenantBill -> {
                          tenantBill.replaceFeeItems(saved.getItemsToCharge());
                          return tenantBillMonthlyPort.save(tenantBill);
                        })
                    .then(Mono.just(saved)));
  }
}
