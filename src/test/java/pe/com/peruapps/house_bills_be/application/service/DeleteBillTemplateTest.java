package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.StartNewBillingPeriodCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdateBillCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DeleteBillTemplateTest {

  private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private static final BillType ELECTRICITY = new BillType("Electricity", "Power", "kWh");

  @Mock private CurrentUserPort currentUserPort;
  @Mock private PropertyPort propertyPort;
  @Mock private BillPort billPort;
  @Mock private BillMonthlyPort billMonthlyPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;
  @Mock private TenantPort tenantPort;

  private User admin;
  private AdministeredPropertyFinder finder;
  private Bill bill;

  @BeforeEach
  void setUp() {
    admin = UserFixtures.admin();
    finder = new AdministeredPropertyFinder(propertyPort);
    lenient().when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    lenient().when(propertyPort.findById(PaymentFixtures.PROPERTY_ID))
        .thenReturn(Mono.just(PaymentFixtures.propertyAdministeredBy(admin.getId())));
    bill = billOf(PaymentFixtures.PROPERTY_ID);
    lenient().when(billPort.findById(bill.getId())).thenReturn(Mono.just(bill));
    lenient().when(billPort.save(any(Bill.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  private static Bill billOf(Id propertyId) {
    return Bill.create(propertyId, "Light", "Monthly light", ELECTRICITY,
        List.of(BillItem.create("", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, BigDecimal.ONE)));
  }

  private DeleteBillUseCaseImpl deleteUseCase() {
    return new DeleteBillUseCaseImpl(currentUserPort, finder, billPort, CLOCK);
  }

  @Test
  void ac1_deletingKeepsTheTemplateWithWhoDeletedItAndWhen() {
    // when / then
    StepVerifier.create(deleteUseCase().execute(PaymentFixtures.PROPERTY_ID, bill.getId())).verifyComplete();
    verify(billPort).save(bill);
    assertAll(
        () -> assertTrue(bill.isDeleted()),
        () -> assertEquals(admin.getId(), bill.getDeletedBy().orElseThrow()),
        () -> assertEquals(NOW, bill.getDeletedAt().orElseThrow()));
  }

  @Test
  void aDeletedTemplateCannotBeDeletedAgainNorEdited() {
    // given
    bill.delete(new Id("someone"), NOW.minusSeconds(60));
    var edit = new UpdateBillCommand(
        PaymentFixtures.PROPERTY_ID, bill.getId(), "Other", "Other", ELECTRICITY, List.of(), false);

    // when / then
    StepVerifier.create(deleteUseCase().execute(PaymentFixtures.PROPERTY_ID, bill.getId()))
        .verifyError(BillNotFoundException.class);
    StepVerifier.create(new UpdateBillUseCaseImpl(
                currentUserPort, finder, billPort, billMonthlyPort, tenantBillMonthlyPort)
            .execute(edit))
        .verifyError(BillNotFoundException.class);
    verify(billPort, never()).save(any());
  }

  @Test
  void aTemplateOfAnotherPropertyIsNotFoundAndNotDeleted() {
    // given
    var elsewhere = billOf(new Id("property-2"));
    when(billPort.findById(elsewhere.getId())).thenReturn(Mono.just(elsewhere));

    // when / then
    StepVerifier.create(deleteUseCase().execute(PaymentFixtures.PROPERTY_ID, elsewhere.getId()))
        .verifyError(BillNotFoundException.class);
    verify(billPort, never()).save(any());
  }

  @Test
  void aTemplateOfAnotherAdminsPropertyIsNotFoundAndNotDeleted() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.tenant()));

    // when / then
    StepVerifier.create(deleteUseCase().execute(PaymentFixtures.PROPERTY_ID, bill.getId()))
        .verifyError(PropertyNotFoundException.class);
    verify(billPort, never()).save(any());
  }

  @Test
  void ac3_theDeletedFilterReachesThePortAndADeletedTemplateIsReadable() {
    // given
    bill.delete(admin.getId(), NOW);
    when(billPort.searchByPropertyId(PaymentFixtures.PROPERTY_ID, true)).thenReturn(Flux.just(bill));

    // when / then
    StepVerifier.create(new ListBillsUseCaseImpl(currentUserPort, finder, billPort)
            .execute(PaymentFixtures.PROPERTY_ID, true))
        .expectNext(bill)
        .verifyComplete();
    StepVerifier.create(new GetBillUseCaseImpl(currentUserPort, finder, billPort)
            .execute(PaymentFixtures.PROPERTY_ID, bill.getId()))
        .assertNext(found -> assertTrue(found.isDeleted()))
        .verifyComplete();
  }

  @Test
  void ac5_noPeriodIsOpenedForADeletedTemplate() {
    // given
    bill.delete(admin.getId(), NOW);
    var useCase = new StartNewBillingPeriodUseCaseImpl(
        billMonthlyPort, billPort, tenantPort, tenantBillMonthlyPort, propertyPort, CLOCK);

    // when / then
    StepVerifier.create(useCase.execute(new StartNewBillingPeriodCommand(bill.getId())))
        .verifyError(IllegalArgumentException.class);
    verify(billMonthlyPort, never()).save(any());
  }

  @Test
  void theOpenPeriodsOfADeletedTemplateAreStillOpen() {
    // given
    var open = BillMonthly.create(bill, YearMonth.of(2026, 12));
    bill.delete(admin.getId(), NOW);
    when(billPort.searchByPropertyId(PaymentFixtures.PROPERTY_ID, true)).thenReturn(Flux.just(bill));
    when(billMonthlyPort.findByBillId(bill.getId())).thenReturn(Flux.just(open));

    // when / then
    StepVerifier.create(new OpenPeriodsFinder(billPort, billMonthlyPort).find(PaymentFixtures.PROPERTY_ID))
        .assertNext(period -> assertEquals(open.getId(), period.billingPeriodId()))
        .verifyComplete();
  }
}
