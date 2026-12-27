package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.BillItemCommand;
import pe.com.peruapps.house_bills_be.application.command.CreateBillCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdateBillCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class BillTemplateUseCasesTest {

  private static final BillType ELECTRICITY = new BillType("Electricity", "Power", "kWh");

  @Mock private CurrentUserPort currentUserPort;
  @Mock private PropertyPort propertyPort;
  @Mock private BillPort billPort;
  @Mock private BillMonthlyPort billMonthlyPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;

  private User admin;
  private AdministeredPropertyFinder finder;
  private Bill bill;
  private BillItem energy;

  @BeforeEach
  void setUp() {
    admin = UserFixtures.admin();
    finder = new AdministeredPropertyFinder(propertyPort);
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    lenient().when(propertyPort.findById(PaymentFixtures.PROPERTY_ID))
        .thenReturn(Mono.just(PaymentFixtures.propertyAdministeredBy(admin.getId())));
    energy = BillItem.create("", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.5"));
    bill = Bill.create(PaymentFixtures.PROPERTY_ID, "Light", "Monthly light", ELECTRICITY, List.of(energy));
    lenient().when(billPort.save(any(Bill.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  private static BillItemCommand fixed(String label, String amount) {
    return new BillItemCommand(Optional.empty(), "", label, ChargeType.PER_TENANT, FeeMode.FIXED,
        amount == null ? null : new BigDecimal(amount));
  }

  private CreateBillUseCaseImpl createUseCase() {
    return new CreateBillUseCaseImpl(currentUserPort, finder, billPort);
  }

  private UpdateBillUseCaseImpl updateUseCase() {
    return new UpdateBillUseCaseImpl(currentUserPort, finder, billPort, billMonthlyPort, tenantBillMonthlyPort);
  }

  private void givenTheBillIsStored() {
    when(billPort.findById(bill.getId())).thenReturn(Mono.just(bill));
  }

  @Test
  void anAdminCreatesATemplateInTheirProperty() {
    // given
    var command = new CreateBillCommand(PaymentFixtures.PROPERTY_ID, "Water", "Monthly water",
        new BillType("Water", "Water service", "m3"), List.of(fixed("Maintenance", "15")));

    // when / then
    StepVerifier.create(createUseCase().execute(command))
        .assertNext(saved -> assertAll(
            () -> assertEquals(PaymentFixtures.PROPERTY_ID, saved.getPropertyId()),
            () -> assertEquals("Water", saved.getName()),
            () -> assertEquals(new BigDecimal("15"), saved.getStructureOfItems().getFirst().getFeeAmount())))
        .verifyComplete();
  }

  @Test
  void aTemplateInAPropertyIDoNotAdministerIsNotFoundAndNothingIsSaved() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.tenant()));
    var command = new CreateBillCommand(PaymentFixtures.PROPERTY_ID, "Water", "Monthly water",
        ELECTRICITY, List.of(fixed("Maintenance", "15")));

    // when / then
    StepVerifier.create(createUseCase().execute(command)).expectError(PropertyNotFoundException.class).verify();
    verify(billPort, never()).save(any());
  }

  @Test
  void aMissingPropertyIsNotFound() {
    // given
    when(propertyPort.findById(new Id("other"))).thenReturn(Mono.empty());
    var command = new CreateBillCommand(new Id("other"), "Water", "Monthly water", ELECTRICITY, List.of(fixed("M", "1")));

    // when / then
    StepVerifier.create(createUseCase().execute(command)).expectError(PropertyNotFoundException.class).verify();
    verify(billPort, never()).save(any());
  }

  @Test
  void anInvalidTemplateIsRejectedAndNothingIsSaved() {
    // given
    var command = new CreateBillCommand(PaymentFixtures.PROPERTY_ID, "Water", "Monthly water",
        ELECTRICITY, List.of(fixed("Maintenance", "0")));

    // when / then
    StepVerifier.create(createUseCase().execute(command)).expectError(InvalidBillException.class).verify();
    verify(billPort, never()).save(any());
  }

  @Test
  void anAdminListsTheTemplatesOfTheirProperty() {
    // given
    when(billPort.searchByPropertyId(PaymentFixtures.PROPERTY_ID, false)).thenReturn(Flux.just(bill));

    // when / then
    StepVerifier.create(new ListBillsUseCaseImpl(currentUserPort, finder, billPort).execute(PaymentFixtures.PROPERTY_ID, false))
        .expectNext(bill)
        .verifyComplete();
  }

  @Test
  void aTemplateOfAnotherPropertyIsNotFound() {
    // given
    var elsewhere = Bill.create(new Id("property-2"), "Gas", "Monthly gas", ELECTRICITY, List.of(energy));
    when(billPort.findById(elsewhere.getId())).thenReturn(Mono.just(elsewhere));

    // when / then
    StepVerifier.create(new GetBillUseCaseImpl(currentUserPort, finder, billPort)
            .execute(PaymentFixtures.PROPERTY_ID, elsewhere.getId()))
        .expectError(BillNotFoundException.class)
        .verify();
  }

  @Test
  void anEditWithoutApplyingChangesOnlyTheTemplate() {
    // given
    givenTheBillIsStored();
    var command = new UpdateBillCommand(PaymentFixtures.PROPERTY_ID, bill.getId(), "Light", "Monthly light",
        ELECTRICITY, List.of(fixed("Maintenance", "15")), false);

    // when / then
    StepVerifier.create(updateUseCase().execute(command))
        .assertNext(result -> assertAll(
            () -> assertEquals("Maintenance", result.bill().getStructureOfItems().getFirst().getLabel()),
            () -> assertEquals(List.of(), result.updatedPeriods())))
        .verifyComplete();
    verify(billMonthlyPort, never()).findByBillId(any());
  }

  @Test
  void anItemSentWithItsIdKeepsItAndAnUnknownIdGetsANewOne() {
    // given
    givenTheBillIsStored();
    var kept = new BillItemCommand(Optional.of(energy.getId()), "", "Energy", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.6"));
    var forged = new BillItemCommand(Optional.of(new Id("not-in-this-bill")), "", "Pump", ChargeType.PER_TENANT, FeeMode.FIXED, BigDecimal.ONE);
    var command = new UpdateBillCommand(PaymentFixtures.PROPERTY_ID, bill.getId(), "Light", "Monthly light",
        ELECTRICITY, List.of(kept, forged), false);

    // when / then
    StepVerifier.create(updateUseCase().execute(command))
        .assertNext(result -> assertAll(
            () -> assertEquals(energy.getId(), result.bill().getStructureOfItems().get(0).getId()),
            () -> assertNotEquals(new Id("not-in-this-bill"), result.bill().getStructureOfItems().get(1).getId())))
        .verifyComplete();
  }

  @Test
  void anEditAppliedToOpenPeriodsChangesThemButNeverACompletedOne() {
    // given
    givenTheBillIsStored();
    var open = BillMonthly.create(bill, YearMonth.of(2026, 12));
    var completed = BillMonthly.reconstitute(new Id("bm-nov"), bill.getId(), YearMonth.of(2026, 11), "Light",
        List.of(BillMonthlyItem.createFromBillItem(energy)), null, null, null, null, BillStatus.COMPLETED, null, null, null);
    var tenantBill = TenantBillMonthly.create(open.getId(), new Id("tenant-1"), BigDecimal.ZERO, null, null,
        null, null, null, open.getItemsToCharge());
    when(billMonthlyPort.findByBillId(bill.getId())).thenReturn(Flux.just(completed, open));
    when(billMonthlyPort.save(any(BillMonthly.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
    when(tenantBillMonthlyPort.findByBillMonthlyId(open.getId())).thenReturn(Flux.just(tenantBill));
    when(tenantBillMonthlyPort.save(any(TenantBillMonthly.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
    var command = new UpdateBillCommand(PaymentFixtures.PROPERTY_ID, bill.getId(), "Light", "Monthly light",
        ELECTRICITY, List.of(fixed("Maintenance", "15")), true);

    // when / then
    StepVerifier.create(updateUseCase().execute(command))
        .assertNext(result -> assertEquals(List.of(open), result.updatedPeriods()))
        .verifyComplete();
    var newItemId = bill.getStructureOfItems().getFirst().getId();
    assertAll(
        () -> assertEquals(List.of(newItemId), open.getItemsToCharge().stream().map(BillMonthlyItem::getBillItemId).toList()),
        () -> assertEquals(List.of(newItemId), tenantBill.getFeeItems().stream().map(TenantBillMonthlyItem::getBillMonthlyItemId).toList()),
        () -> assertEquals(List.of(energy.getId()), completed.getItemsToCharge().stream().map(BillMonthlyItem::getBillItemId).toList()));
    verify(billMonthlyPort, never()).save(completed);
  }

  @Test
  void anInvalidEditSavesNothing() {
    // given
    givenTheBillIsStored();
    var command = new UpdateBillCommand(PaymentFixtures.PROPERTY_ID, bill.getId(), "Light", "Monthly light",
        ELECTRICITY, List.of(), true);

    // when / then
    StepVerifier.create(updateUseCase().execute(command)).expectError(InvalidBillException.class).verify();
    verify(billPort, never()).save(any());
    verify(billMonthlyPort, never()).findByBillId(any());
  }
}
