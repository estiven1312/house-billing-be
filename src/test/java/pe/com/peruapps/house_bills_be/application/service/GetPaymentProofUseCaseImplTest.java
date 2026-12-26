package pe.com.peruapps.house_bills_be.application.service;

import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.PaymentProofNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.FileStoragePort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetPaymentProofUseCaseImplTest {

  private static final StoredFile PROOF =
      new StoredFile("receipt.pdf", "application/pdf", new byte[] {'%', 'P', 'D', 'F'});
  private static final Id ADMIN_ID = new Id("admin-1");

  @Mock private CurrentUserPort currentUserPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;
  @Mock private TenantPort tenantPort;
  @Mock private PropertyPort propertyPort;
  @Mock private FileStoragePort fileStoragePort;

  private GetPaymentProofUseCaseImpl useCase;
  private User owner;
  private TenantBillMonthly bill;

  @BeforeEach
  void setUp() {
    useCase =
        new GetPaymentProofUseCaseImpl(
            currentUserPort, tenantBillMonthlyPort, tenantPort, propertyPort, fileStoragePort);
    owner = UserFixtures.tenant();
    var tenant = PaymentFixtures.tenantOf(owner.getId());
    bill = PaymentFixtures.billOf(tenant);
    bill.markAsPaid(java.time.Instant.parse("2027-01-05T10:00:00Z"), "file-1");
    when(tenantBillMonthlyPort.findById(bill.getId())).thenReturn(Mono.just(bill));
    when(tenantPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));
    when(propertyPort.findById(PaymentFixtures.PROPERTY_ID))
        .thenReturn(Mono.just(PaymentFixtures.propertyAdministeredBy(ADMIN_ID)));
    when(fileStoragePort.read("file-1")).thenReturn(Mono.just(PROOF));
  }

  @Test
  void theOwningTenantGetsTheProof() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(owner));

    // when / then
    StepVerifier.create(useCase.execute(bill.getId())).expectNext(PROOF).verifyComplete();
  }

  @Test
  void theAdminOfThePropertyGetsTheProof() {
    // given
    var admin = UserFixtures.admin();
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    when(propertyPort.findById(PaymentFixtures.PROPERTY_ID))
        .thenReturn(Mono.just(PaymentFixtures.propertyAdministeredBy(admin.getId())));

    // when / then
    StepVerifier.create(useCase.execute(bill.getId())).expectNext(PROOF).verifyComplete();
  }

  @Test
  void anyoneElseIsNotFound() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.admin()));

    // when / then
    StepVerifier.create(useCase.execute(bill.getId()))
        .expectError(TenantBillNotFoundException.class)
        .verify();
  }

  @Test
  void aMonthPaidWithoutAProofHasNoProofToReturn() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(owner));
    var tenant = PaymentFixtures.tenantOf(owner.getId());
    var withoutProof = PaymentFixtures.billOf(tenant);
    withoutProof.markAsPaid(java.time.Instant.parse("2027-01-05T10:00:00Z"), null);
    when(tenantBillMonthlyPort.findById(withoutProof.getId())).thenReturn(Mono.just(withoutProof));
    when(tenantPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));

    // when / then
    StepVerifier.create(useCase.execute(withoutProof.getId()))
        .expectError(PaymentProofNotFoundException.class)
        .verify();
  }

  @Test
  void aProofLinkedButMissingFromStorageIsNotFound() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(owner));
    when(fileStoragePort.read("file-1")).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(useCase.execute(bill.getId()))
        .expectError(PaymentProofNotFoundException.class)
        .verify();
  }
}
