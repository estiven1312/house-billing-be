package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.TenantAlreadyRegisteredException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.TenantBillMonthlyDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.TenantDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveTenantBillMonthlyRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveTenantRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class TenantPersistenceAdaptersTest {

  @Mock private ReactiveTenantRepository tenantRepository;
  @Mock private ReactiveTenantBillMonthlyRepository tenantBillRepository;

  private TenantDocument tenant(String id) {
    return new TenantDocument(
        id, "property-1", "user-1", true, LocalDate.of(2026, 3, 1), null, "12345678", "NATIONAL_ID");
  }

  private TenantBillMonthlyDocument tenantBill(String id) {
    return new TenantBillMonthlyDocument(
        id, "bm-1", "tenant-1", BigDecimal.ZERO, BigDecimal.TEN, null, BigDecimal.ZERO,
        BigDecimal.ZERO, null, List.of(), null, "IN_PROGRESS", null, null, null);
  }

  @Test
  void findByPropertyIdReturnsThePropertyTenants() {
    // given
    var adapter = new TenantPersistenceAdapter(tenantRepository, new TenantDocumentMapper());
    when(tenantRepository.findByPropertyId("property-1")).thenReturn(Flux.just(tenant("tenant-1")));

    // when / then
    StepVerifier.create(adapter.findByPropertyId(new Id("property-1")))
        .expectNextMatches(tenant -> tenant.getId().equals(new Id("tenant-1")))
        .verifyComplete();
  }

  @Test
  void saveStoresTheTenantAndReturnsIt() {
    // given
    var adapter = new TenantPersistenceAdapter(tenantRepository, new TenantDocumentMapper());
    when(tenantRepository.save(any(TenantDocument.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
    var tenant = new TenantDocumentMapper().toDomain(tenant("tenant-1"));

    // when / then
    StepVerifier.create(adapter.save(tenant))
        .expectNextMatches(saved -> saved.getId().equals(new Id("tenant-1")))
        .verifyComplete();
  }

  @Test
  void aDuplicateKeyOnSaveBecomesTenantAlreadyRegistered() {
    // given
    var adapter = new TenantPersistenceAdapter(tenantRepository, new TenantDocumentMapper());
    when(tenantRepository.save(any(TenantDocument.class))).thenReturn(Mono.error(new DuplicateKeyException("dup")));
    var tenant = new TenantDocumentMapper().toDomain(tenant("tenant-1"));

    // when / then
    StepVerifier.create(adapter.save(tenant)).verifyError(TenantAlreadyRegisteredException.class);
  }

  @Test
  void findActiveByPropertyIdAndDocumentOnlyAsksForActiveTenantsOfThatDocument() {
    // given
    var adapter = new TenantPersistenceAdapter(tenantRepository, new TenantDocumentMapper());
    when(tenantRepository.findByPropertyIdAndActiveAndIdentifierDocumentTypeAndIdentifierDocumentNumber(
            "property-1", true, "NATIONAL_ID", "12345678"))
        .thenReturn(Flux.just(tenant("tenant-1")));

    // when / then
    StepVerifier.create(adapter.findActiveByPropertyIdAndDocument(
            new Id("property-1"), TypeIdentifierDocument.NATIONAL_ID, "12345678"))
        .expectNextCount(1)
        .verifyComplete();
  }

  @Test
  void findByBillMonthlyIdReturnsTheTenantBillsOfThePeriod() {
    // given
    var adapter =
        new TenantBillMonthlyPersistenceAdapter(tenantBillRepository, new TenantBillMonthlyDocumentMapper());
    when(tenantBillRepository.findByBillMonthlyId("bm-1"))
        .thenReturn(Flux.just(tenantBill("tbm-1"), tenantBill("tbm-2")));

    // when / then
    StepVerifier.create(adapter.findByBillMonthlyId(new Id("bm-1")))
        .expectNextMatches(bill -> bill.getCurrentMonthMeasure().equals(BigDecimal.TEN))
        .expectNextCount(1)
        .verifyComplete();
  }

  @Test
  void aSecondTenantBillOfTheSamePeriodIsADomainError() {
    // given
    var adapter =
        new TenantBillMonthlyPersistenceAdapter(tenantBillRepository, new TenantBillMonthlyDocumentMapper());
    var bill =
        TenantBillMonthly.create(
            new Id("bm-1"), new Id("tenant-1"), null, null, null, null, null, null, List.of());
    when(tenantBillRepository.save(any(TenantBillMonthlyDocument.class)))
        .thenReturn(Mono.error(new DuplicateKeyException("E11000")));

    // when / then
    StepVerifier.create(adapter.save(bill))
        .expectError(TenantBillAlreadyExistsException.class)
        .verify();
  }

  @Test
  void findByUserIdReturnsEveryTenancyOfTheUser() {
    // given
    var adapter = new TenantPersistenceAdapter(tenantRepository, new TenantDocumentMapper());
    when(tenantRepository.findByUserId("user-1"))
        .thenReturn(Flux.just(tenant("tenant-1"), tenant("tenant-2")));

    // when / then
    StepVerifier.create(adapter.findByUserId(new Id("user-1")))
        .expectNextMatches(tenant -> tenant.getId().equals(new Id("tenant-1")))
        .expectNextMatches(tenant -> tenant.getId().equals(new Id("tenant-2")))
        .verifyComplete();
  }
}
