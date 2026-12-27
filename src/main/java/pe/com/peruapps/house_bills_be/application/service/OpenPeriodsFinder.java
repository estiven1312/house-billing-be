package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.result.OpenPeriod;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;

/**
 * The billing periods of a property that are not COMPLETED yet. A period stays open when its bill
 * template is deleted.
 */
@Component
@RequiredArgsConstructor
public class OpenPeriodsFinder {

  private final BillPort billPort;
  private final BillMonthlyPort billMonthlyPort;

  public Flux<OpenPeriod> find(Id propertyId) {
    return billPort
        .searchByPropertyId(propertyId, true)
        .concatMap(
            bill ->
                billMonthlyPort
                    .findByBillId(bill.getId())
                    .filter(period -> !period.isClosed())
                    .map(period -> toOpenPeriod(bill.getName(), period)));
  }

  private OpenPeriod toOpenPeriod(String billName, BillMonthly period) {
    return new OpenPeriod(period.getId(), billName, period.getBillingPeriod());
  }
}
