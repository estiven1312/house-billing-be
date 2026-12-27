package pe.com.peruapps.house_bills_be.application.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class MonthlyRunSkipsClosedPropertiesTest {

  private static final Id ADMIN = new Id("admin-1");

  @Mock private BillMonthlyPort billMonthlyPort;
  @Mock private BillPort billPort;
  @Mock private TenantPort tenantPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;
  @Mock private PropertyPort propertyPort;

  private StartNewBillingPeriodUseCaseImpl useCase() {
    return new StartNewBillingPeriodUseCaseImpl(
        billMonthlyPort, billPort, tenantPort, tenantBillMonthlyPort, propertyPort,
        Clock.fixed(Instant.parse("2027-01-01T06:00:00Z"), ZoneOffset.UTC));
  }

  private static Bill billOf(Property property) {
    return Bill.create(property.getId(), "Light", "Monthly light", new BillType("Electricity", "Power", "kWh"),
        List.of(BillItem.create("", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, BigDecimal.ONE)));
  }

  @Test
  void theRunOpensNoPeriodForAnInactiveOrDeletedProperty() {
    // given
    var inactive = Property.create("Inactive", "St 1", "", ADMIN, null);
    inactive.deactivate();
    var deleted = Property.create("Deleted", "St 2", "", ADMIN, null);
    deleted.delete(ADMIN, Instant.parse("2026-12-20T00:00:00Z"));
    when(billPort.findAllNotDeleted()).thenReturn(Flux.just(billOf(inactive), billOf(deleted)));
    when(propertyPort.findById(inactive.getId())).thenReturn(Mono.just(inactive));
    when(propertyPort.findById(deleted.getId())).thenReturn(Mono.just(deleted));

    // when / then
    StepVerifier.create(useCase().executeForAllBills()).verifyComplete();
    verify(billMonthlyPort, never()).save(any());
  }

  @Test
  void theRunOpensAPeriodForAnActiveProperty() {
    // given
    var active = Property.create("Active", "St 3", "", ADMIN, null);
    var bill = billOf(active);
    when(billPort.findAllNotDeleted()).thenReturn(Flux.just(bill));
    when(propertyPort.findById(active.getId())).thenReturn(Mono.just(active));
    when(billMonthlyPort.findByBillIdAndBillingPeriod(any(), any(YearMonth.class))).thenReturn(Mono.empty());
    when(billMonthlyPort.save(any(BillMonthly.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
    when(tenantPort.findByPropertyId(active.getId())).thenReturn(Flux.empty());

    // when / then
    StepVerifier.create(useCase().executeForAllBills()).expectNextCount(1).verifyComplete();
  }
}
