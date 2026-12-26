package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.RegisterReadingCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodClosedException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidReadingException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class RegisterReadingUseCaseImplTest {

  @Mock private CurrentUserPort currentUserPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;
  @Mock private TenantPort tenantPort;
  @Mock private BillMonthlyPort billMonthlyPort;

  private RegisterReadingUseCaseImpl useCase;
  private User user;
  private Tenant tenant;
  private BillMonthly december;
  private TenantBillMonthly decemberBill;

  @BeforeEach
  void setUp() {
    useCase =
        new RegisterReadingUseCaseImpl(
            currentUserPort,
            new OwnedTenantBillFinder(tenantBillMonthlyPort, tenantPort),
            tenantBillMonthlyPort,
            billMonthlyPort);
    user = UserFixtures.tenant();
    tenant = PaymentFixtures.tenantOf(user.getId());
    december = BillMonthly.create(electricity(), java.time.YearMonth.of(2026, 12));
    decemberBill = billOf(december, "4000");
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(user));
    when(tenantBillMonthlyPort.findById(decemberBill.getId())).thenReturn(Mono.just(decemberBill));
    when(tenantPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));
  }

  private static Bill electricity() {
    return Bill.create(
        PaymentFixtures.PROPERTY_ID,
        "Electricity",
        "Monthly electricity",
        new BillType("Electricity", "Power", "kWh"),
        List.of(BillItem.create("Energy", "kWh", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.85"))));
  }

  private TenantBillMonthly billOf(BillMonthly period, String previous) {
    return TenantBillMonthly.create(
        period.getId(), tenant.getId(), new BigDecimal(previous), null, null, null, null, null, List.of());
  }

  private void givenDecemberIsOpen() {
    when(billMonthlyPort.findById(december.getId())).thenReturn(Mono.just(december));
    when(tenantBillMonthlyPort.save(any(TenantBillMonthly.class)))
        .thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  private BillMonthly givenJanuaryExists() {
    var january = BillMonthly.create(electricity(), java.time.YearMonth.of(2027, 1));
    when(billMonthlyPort.findByBillIdAndBillingPeriod(december.getBillId(), java.time.YearMonth.of(2027, 1)))
        .thenReturn(Mono.just(january));
    return january;
  }

  @Test
  void theOwnerSendsAReadingForAnOpenPeriodAfterTheMonthEnded() {
    // given
    givenDecemberIsOpen();
    when(billMonthlyPort.findByBillIdAndBillingPeriod(december.getBillId(), java.time.YearMonth.of(2027, 1)))
        .thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("4100"))))
        .assertNext(
            saved ->
                assertAll(
                    () -> assertEquals(new BigDecimal("4100"), saved.getCurrentMonthMeasure()),
                    () -> assertEquals(new BigDecimal("100"), saved.getConsumption())))
        .verifyComplete();
    verify(tenantBillMonthlyPort).save(decemberBill);
  }

  @Test
  void theNextOpenPeriodFollowsTheNewReading() {
    // given
    givenDecemberIsOpen();
    var january = givenJanuaryExists();
    var januaryBill = billOf(january, "0");
    when(tenantBillMonthlyPort.findByBillMonthlyId(january.getId())).thenReturn(Flux.just(januaryBill));

    // when
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("4100"))))
        .expectNextCount(1)
        .verifyComplete();

    // then
    assertEquals(new BigDecimal("4100"), januaryBill.getLastMonthMeasure());
    verify(tenantBillMonthlyPort).save(januaryBill);
  }

  @Test
  void aNextPeriodWithAManualOrOpeningPreviousReadingIsNotChanged() {
    // given
    givenDecemberIsOpen();
    var january = givenJanuaryExists();
    var januaryBill = billOf(january, "4102");
    januaryBill.markPreviousReadingAsOpening();
    when(tenantBillMonthlyPort.findByBillMonthlyId(january.getId())).thenReturn(Flux.just(januaryBill));

    // when
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("4100"))))
        .expectNextCount(1)
        .verifyComplete();

    // then
    assertEquals(new BigDecimal("4102"), januaryBill.getLastMonthMeasure());
    verify(tenantBillMonthlyPort, never()).save(januaryBill);
  }

  @Test
  void aNextPeriodWithAManualPreviousReadingIsNotChanged() {
    // given
    givenDecemberIsOpen();
    var january = givenJanuaryExists();
    var januaryBill =
        TenantBillMonthly.reconstitute(
            new pe.com.peruapps.house_bills_be.domain.vo.Id("jan-row"), january.getId(), tenant.getId(),
            new BigDecimal("4095"), BigDecimal.ZERO, null, null, null, null, List.of(), null,
            pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus.IN_PROGRESS,
            pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus.NOT_PAYED, null,
            pe.com.peruapps.house_bills_be.domain.enums.PreviousReadingSource.MANUAL);
    when(tenantBillMonthlyPort.findByBillMonthlyId(january.getId())).thenReturn(Flux.just(januaryBill));

    // when
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("4100"))))
        .expectNextCount(1)
        .verifyComplete();

    // then
    assertEquals(new BigDecimal("4095"), januaryBill.getLastMonthMeasure());
    verify(tenantBillMonthlyPort, never()).save(januaryBill);
  }

  @Test
  void aCompletedNextPeriodIsNeverChanged() {
    // given
    givenDecemberIsOpen();
    var january =
        BillMonthly.reconstitute(
            new pe.com.peruapps.house_bills_be.domain.vo.Id("jan"), december.getBillId(),
            java.time.YearMonth.of(2027, 1), "Electricity", december.getItemsToCharge(),
            null, null, null, null, BillStatus.COMPLETED, null, null, null);
    when(billMonthlyPort.findByBillIdAndBillingPeriod(december.getBillId(), java.time.YearMonth.of(2027, 1)))
        .thenReturn(Mono.just(january));

    // when
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("4100"))))
        .expectNextCount(1)
        .verifyComplete();

    // then
    verify(tenantBillMonthlyPort, never()).findByBillMonthlyId(january.getId());
    verify(tenantBillMonthlyPort, times(1)).save(any());
  }

  @Test
  void aReadingForACompletedPeriodIsRejectedAndNothingIsSaved() {
    // given
    var completed =
        BillMonthly.reconstitute(
            december.getId(), december.getBillId(), december.getBillingPeriod(), "Electricity",
            december.getItemsToCharge(), null, null, null, null, BillStatus.COMPLETED, null, null, null);
    when(billMonthlyPort.findById(december.getId())).thenReturn(Mono.just(completed));

    // when / then
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("4100"))))
        .expectError(BillingPeriodClosedException.class)
        .verify();
    verify(tenantBillMonthlyPort, never()).save(any());
  }

  @Test
  void aReadingBelowThePreviousOneIsRejectedAndNothingIsSaved() {
    // given
    when(billMonthlyPort.findById(december.getId())).thenReturn(Mono.just(december));

    // when / then
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("3999"))))
        .expectError(InvalidReadingException.class)
        .verify();
    verify(tenantBillMonthlyPort, never()).save(any());
  }

  @Test
  void anotherUsersBillIsNotFoundAndNothingIsSaved() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.admin()));

    // when / then
    StepVerifier.create(useCase.execute(new RegisterReadingCommand(decemberBill.getId(), new BigDecimal("4100"))))
        .expectError(TenantBillNotFoundException.class)
        .verify();
    verify(tenantBillMonthlyPort, never()).save(any());
  }
}
