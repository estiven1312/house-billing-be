package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.RegisterTenantCommand;
import pe.com.peruapps.house_bills_be.application.port.PasswordGeneratorPort;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidTenantException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantAlreadyRegisteredException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class RegisterTenantUseCaseImplTest {

  private static final String GENERATED_PASSWORD = "generated-for-tests";

  @Mock private CurrentUserPort currentUserPort;
  @Mock private PropertyPort propertyPort;
  @Mock private TenantPort tenantPort;
  @Mock private UserPort userPort;
  @Mock private PasswordHasherPort passwordHasherPort;
  @Mock private PasswordGeneratorPort passwordGeneratorPort;
  @Mock private UsernameAssigner usernameAssigner;
  @Mock private BillPort billPort;
  @Mock private BillMonthlyPort billMonthlyPort;

  private User admin;
  private Property tower;
  private Bill electricity;
  private RegisterTenantUseCaseImpl useCase;

  @BeforeEach
  void setUp() {
    admin = UserFixtures.admin();
    tower = Property.create("Tower", "Main St 1", "Downtown", admin.getId(), null);
    electricity =
        Bill.create(
            tower.getId(), "Electricity", "Power", new BillType("Electricity", "Power", "kWh"),
            List.of(BillItem.create("Energy", "kWh", ChargeType.PER_CONSUME, FeeMode.FIXED, BigDecimal.ONE)));
    var createUserUseCase =
        new CreateUserUseCaseImpl(userPort, passwordHasherPort, usernameAssigner, new UsernameRules());
    useCase =
        new RegisterTenantUseCaseImpl(
            currentUserPort,
            new AdministeredPropertyFinder(propertyPort),
            new PropertyTenants(tenantPort, userPort),
            new OpenPeriodsFinder(billPort, billMonthlyPort),
            createUserUseCase,
            passwordGeneratorPort,
            tenantPort,
            userPort);
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    lenient().when(propertyPort.findById(tower.getId())).thenReturn(Mono.just(tower));
    lenient().when(tenantPort.findActiveByPropertyIdAndDocument(any(), any(), any())).thenReturn(Flux.empty());
    lenient().when(billPort.searchByPropertyId(tower.getId(), true)).thenReturn(Flux.empty());
    lenient().when(passwordGeneratorPort.generate()).thenReturn(GENERATED_PASSWORD);
    lenient().when(passwordHasherPort.hash(GENERATED_PASSWORD)).thenReturn(Mono.just("hashed"));
    lenient().when(usernameAssigner.assign(any(), any(), any())).thenReturn(Mono.just("aperez-ab12"));
    lenient().when(userPort.save(any(User.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
    lenient().when(userPort.deleteById(any())).thenReturn(Mono.empty());
    lenient().when(tenantPort.save(any(Tenant.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  private RegisterTenantCommand command(String name, LocalDate moveOut) {
    return new RegisterTenantCommand(
        tower.getId(), name, "Perez", "ana@mail.com", "+51987654321", TypeIdentifierDocument.NATIONAL_ID,
        " 12345678 ", LocalDate.of(2026, 12, 1), moveOut);
  }

  @Test
  void aNewTenantAccountIsCreatedWithTheGeneratedPasswordAndTheTenantIsSaved() {
    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null)))
        .assertNext(registered -> assertAll(
            () -> assertEquals(Role.TENANT, registered.user().getRole()),
            () -> assertEquals("aperez-ab12", registered.user().getUserName()),
            () -> assertEquals(GENERATED_PASSWORD, registered.initialPassword()),
            () -> assertEquals(registered.user().getId(), registered.tenant().getUserId()),
            () -> assertEquals(tower.getId(), registered.tenant().getPropertyId()),
            () -> assertEquals("12345678", registered.tenant().getIdentifierDocumentNumber()),
            () -> assertTrue(registered.tenant().getIsActive())))
        .verifyComplete();
    var saved = ArgumentCaptor.forClass(User.class);
    verify(userPort).save(saved.capture());
    assertEquals("hashed", saved.getValue().getPasswordHash());
    verify(tenantPort).save(any(Tenant.class));
  }

  @Test
  void theUsernameLettersComeFromThePropertyId() {
    // when
    StepVerifier.create(useCase.execute(command("Ana", null))).expectNextCount(1).verifyComplete();

    // then
    verify(usernameAssigner).assign("Ana", "Perez", Optional.of(tower.getId()));
  }

  @Test
  void theInitialPasswordIsNotInTheStringFormOfTheResult() {
    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null)))
        .assertNext(registered -> assertFalse(registered.toString().contains(GENERATED_PASSWORD)))
        .verifyComplete();
  }

  @Test
  void aSecondActiveTenantWithTheSameDocumentIsRejectedAndNoAccountIsCreated() {
    // given
    var existing =
        Tenant.createTenant(
            tower.getId(), new Id("user-1"), true, LocalDate.of(2026, 1, 1), null, "12345678",
            TypeIdentifierDocument.NATIONAL_ID);
    when(tenantPort.findActiveByPropertyIdAndDocument(
            tower.getId(), TypeIdentifierDocument.NATIONAL_ID, "12345678"))
        .thenReturn(Flux.just(existing));

    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null))).verifyError(TenantAlreadyRegisteredException.class);
    verify(userPort, never()).save(any());
    verify(tenantPort, never()).save(any());
  }

  @Test
  void aTenantThatCannotBeSavedDeletesTheNewAccountAndTheErrorIsPropagated() {
    // given
    when(tenantPort.save(any(Tenant.class))).thenReturn(Mono.error(new IllegalStateException("db down")));

    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null))).verifyErrorMessage("db down");
    var created = ArgumentCaptor.forClass(User.class);
    verify(userPort).save(created.capture());
    verify(userPort).deleteById(created.getValue().getId());
  }

  @Test
  void aCancelledRegistrationDeletesTheNewAccount() {
    // given
    when(tenantPort.save(any(Tenant.class))).thenReturn(Mono.never());

    // when
    var subscriber = StepVerifier.create(useCase.execute(command("Ana", null))).thenAwait().thenCancel();
    subscriber.verify(java.time.Duration.ofSeconds(2));

    // then
    var created = ArgumentCaptor.forClass(User.class);
    verify(userPort).save(created.capture());
    verify(userPort).deleteById(created.getValue().getId());
  }

  @Test
  void aConcurrentDuplicateRejectedByTheTenantSaveAnswersConflictAndDeletesTheAccount() {
    // given
    when(tenantPort.save(any(Tenant.class))).thenReturn(Mono.error(new TenantAlreadyRegisteredException()));

    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null))).verifyError(TenantAlreadyRegisteredException.class);
    var created = ArgumentCaptor.forClass(User.class);
    verify(userPort).save(created.capture());
    verify(userPort).deleteById(created.getValue().getId());
  }

  @Test
  void aFailedAccountDeletionDoesNotHideTheOriginalError() {
    // given
    when(tenantPort.save(any(Tenant.class))).thenReturn(Mono.error(new IllegalStateException("db down")));
    when(userPort.deleteById(any())).thenReturn(Mono.error(new IllegalStateException("delete failed")));

    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null))).verifyErrorMessage("db down");
  }

  @Test
  void aPropertyOfAnotherAdminIsNotFoundAndNothingIsCreated() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.tenant()));

    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null))).verifyError(PropertyNotFoundException.class);
    verify(userPort, never()).save(any());
    verify(tenantPort, never()).save(any());
  }

  @Test
  void invalidDataIsRejectedBeforeAnyAccountIsCreated() {
    // when / then
    StepVerifier.create(useCase.execute(command(" ", null))).verifyError(InvalidTenantException.class);
    StepVerifier.create(useCase.execute(command("Ana", LocalDate.of(2026, 11, 30))))
        .verifyErrorMessage("The move-out date cannot be before the move-in date");
    StepVerifier.create(useCase.execute(new RegisterTenantCommand(
            tower.getId(), "Ana", "Perez", "not-an-email", "+51987654321", TypeIdentifierDocument.PASSPORT, "X1",
            LocalDate.of(2026, 12, 1), null)))
        .verifyError(IllegalArgumentException.class);
    StepVerifier.create(useCase.execute(new RegisterTenantCommand(
            tower.getId(), "Ana", "Perez", "ana@mail.com", "+51987654321", null, "X1",
            LocalDate.of(2026, 12, 1), null)))
        .verifyErrorMessage("The tenant document type is required");
    verify(userPort, never()).save(any());
    verify(tenantPort, never()).save(any());
  }

  @Test
  void theOpenPeriodsOfThePropertyAreListedAndNobodyIsAddedToThem() {
    // given
    var open = BillMonthly.create(electricity, YearMonth.of(2026, 12));
    var closed = BillMonthly.create(electricity, YearMonth.of(2026, 11));
    closed.setConsumptionInBill(BigDecimal.ONE, BigDecimal.ONE);
    closed.markAsCompleted();
    when(billPort.searchByPropertyId(tower.getId(), true)).thenReturn(Flux.just(electricity));
    when(billMonthlyPort.findByBillId(electricity.getId())).thenReturn(Flux.just(closed, open));

    // when / then
    StepVerifier.create(useCase.execute(command("Ana", null)))
        .assertNext(registered -> assertAll(
            () -> assertEquals(1, registered.openPeriodsWithoutTenant().size()),
            () -> assertEquals(open.getId(), registered.openPeriodsWithoutTenant().getFirst().billingPeriodId()),
            () -> assertEquals("Electricity", registered.openPeriodsWithoutTenant().getFirst().billName()),
            () -> assertEquals(YearMonth.of(2026, 12), registered.openPeriodsWithoutTenant().getFirst().billingPeriod())))
        .verifyComplete();
  }
}
