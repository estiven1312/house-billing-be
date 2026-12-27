package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.RegisterPaymentCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.FileStoragePort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.FileOrigin;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class RegisterPaymentUseCaseImplTest {

  private static final Instant NOW = Instant.parse("2027-01-05T10:00:00Z");

  @Mock private CurrentUserPort currentUserPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;
  @Mock private TenantPort tenantPort;
  @Mock private FileStoragePort fileStoragePort;

  private RegisterPaymentUseCaseImpl useCase;
  private User user;
  private Tenant tenant;
  private TenantBillMonthly bill;

  @BeforeEach
  void setUp() {
    useCase =
        new RegisterPaymentUseCaseImpl(
            currentUserPort,
            new OwnedTenantBillFinder(tenantBillMonthlyPort, tenantPort),
            tenantBillMonthlyPort,
            tenantPort,
            fileStoragePort,
            Clock.fixed(NOW, ZoneOffset.UTC));
    user = UserFixtures.tenant();
    tenant = PaymentFixtures.tenantOf(user.getId());
    bill = PaymentFixtures.billOf(tenant);
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(user));
  }

  private FileOrigin origin() {
    return new FileOrigin(tenant.getPropertyId(), user.getId());
  }

  private void givenTheStoredBill() {
    when(tenantBillMonthlyPort.findById(bill.getId())).thenReturn(Mono.just(bill));
    when(tenantPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));
  }

  @Test
  void theOwnerMarksTheMonthPaidWithAProof() {
    // given
    givenTheStoredBill();
    when(fileStoragePort.store(any(StoredFile.class), eq(origin()))).thenReturn(Mono.just("file-1"));
    when(tenantBillMonthlyPort.save(bill)).thenReturn(Mono.just(bill));
    var command = new RegisterPaymentCommand(bill.getId(), Optional.of(PaymentFixtures.pdfProof()));

    // when / then
    StepVerifier.create(useCase.execute(command))
        .assertNext(
            saved ->
                assertAll(
                    () -> assertTrue(saved.isPaid()),
                    () -> assertEquals(NOW, saved.getPaidAt()),
                    () -> assertEquals("file-1", saved.getPaymentBillFileId())))
        .verifyComplete();
  }

  @Test
  void theOwnerMarksTheMonthPaidWithoutAProof() {
    // given
    givenTheStoredBill();
    when(tenantBillMonthlyPort.save(bill)).thenReturn(Mono.just(bill));
    var command = new RegisterPaymentCommand(bill.getId(), Optional.empty());

    // when / then
    StepVerifier.create(useCase.execute(command))
        .assertNext(
            saved ->
                assertAll(
                    () -> assertTrue(saved.isPaid()),
                    () -> assertNull(saved.getPaymentBillFileId())))
        .verifyComplete();
    verify(fileStoragePort, never()).store(any(), any());
  }

  @Test
  void anotherUsersTenantBillIsNotFoundAndNothingIsStored() {
    // given
    givenTheStoredBill();
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.admin()));
    var command = new RegisterPaymentCommand(bill.getId(), Optional.of(PaymentFixtures.pdfProof()));

    // when / then
    StepVerifier.create(useCase.execute(command))
        .expectError(TenantBillNotFoundException.class)
        .verify();
    verify(fileStoragePort, never()).store(any(), any());
    verify(tenantBillMonthlyPort, never()).save(any());
  }

  @Test
  void aMissingTenantBillIsNotFound() {
    // given
    var missing = new Id("missing");
    when(tenantBillMonthlyPort.findById(missing)).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(useCase.execute(new RegisterPaymentCommand(missing, Optional.empty())))
        .expectError(TenantBillNotFoundException.class)
        .verify();
  }

  @Test
  void aProofSentAfterPayingWithoutOneIsLinkedAndTheDateUpdated() {
    // given
    givenTheStoredBill();
    bill.markAsPaid(Instant.parse("2027-01-01T00:00:00Z"), null);
    when(fileStoragePort.store(any(StoredFile.class), eq(origin()))).thenReturn(Mono.just("file-1"));
    when(tenantBillMonthlyPort.save(bill)).thenReturn(Mono.just(bill));
    var command = new RegisterPaymentCommand(bill.getId(), Optional.of(PaymentFixtures.pdfProof()));

    // when / then
    StepVerifier.create(useCase.execute(command))
        .assertNext(
            saved ->
                assertAll(
                    () -> assertEquals("file-1", saved.getPaymentBillFileId()),
                    () -> assertEquals(NOW, saved.getPaidAt())))
        .verifyComplete();
  }

  @Test
  void aNewProofReplacesTheLinkedOneAndUpdatesTheDate() {
    // given
    givenTheStoredBill();
    bill.markAsPaid(Instant.parse("2027-01-01T00:00:00Z"), "old-file");
    when(fileStoragePort.store(any(StoredFile.class), eq(origin()))).thenReturn(Mono.just("new-file"));
    when(fileStoragePort.markDeleted("old-file", user.getId(), NOW)).thenReturn(Mono.empty());
    when(tenantBillMonthlyPort.save(bill)).thenReturn(Mono.just(bill));
    var command = new RegisterPaymentCommand(bill.getId(), Optional.of(PaymentFixtures.pdfProof()));

    // when / then
    StepVerifier.create(useCase.execute(command))
        .assertNext(
            saved ->
                assertAll(
                    () -> assertEquals("new-file", saved.getPaymentBillFileId()),
                    () -> assertEquals(NOW, saved.getPaidAt())))
        .verifyComplete();
  }

  @Test
  void aReplacedProofIsMarkedDeletedOnlyAfterThePaymentIsSaved() {
    // given
    givenTheStoredBill();
    bill.markAsPaid(Instant.parse("2027-01-01T00:00:00Z"), "old-file");
    when(fileStoragePort.store(any(StoredFile.class), eq(origin()))).thenReturn(Mono.just("new-file"));
    when(tenantBillMonthlyPort.save(bill)).thenReturn(Mono.error(new IllegalStateException("not saved")));
    var command = new RegisterPaymentCommand(bill.getId(), Optional.of(PaymentFixtures.pdfProof()));

    // when / then
    StepVerifier.create(useCase.execute(command)).verifyError(IllegalStateException.class);
    verify(fileStoragePort, never()).markDeleted(any(), any(), any());
  }

  @Test
  void aSavedPaymentStandsEvenIfTheOldProofCannotBeMarkedDeleted() {
    // given
    givenTheStoredBill();
    bill.markAsPaid(Instant.parse("2027-01-01T00:00:00Z"), "old-file");
    when(fileStoragePort.store(any(StoredFile.class), eq(origin()))).thenReturn(Mono.just("new-file"));
    when(tenantBillMonthlyPort.save(bill)).thenReturn(Mono.just(bill));
    when(fileStoragePort.markDeleted("old-file", user.getId(), NOW))
        .thenReturn(Mono.error(new IllegalStateException("mark failed")));
    var command = new RegisterPaymentCommand(bill.getId(), Optional.of(PaymentFixtures.pdfProof()));

    // when / then
    StepVerifier.create(useCase.execute(command))
        .assertNext(saved -> assertEquals("new-file", saved.getPaymentBillFileId()))
        .verifyComplete();
  }

  @Test
  void payingAgainWithoutAFileKeepsTheLinkedProof() {
    // given
    givenTheStoredBill();
    bill.markAsPaid(Instant.parse("2027-01-01T00:00:00Z"), "old-file");
    when(tenantBillMonthlyPort.save(bill)).thenReturn(Mono.just(bill));

    // when / then
    StepVerifier.create(useCase.execute(new RegisterPaymentCommand(bill.getId(), Optional.empty())))
        .assertNext(saved -> assertEquals("old-file", saved.getPaymentBillFileId()))
        .verifyComplete();
    verify(fileStoragePort, never()).markDeleted(any(), any(), any());
  }
}
