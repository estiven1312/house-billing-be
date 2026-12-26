package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.UpdateTenantCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidTenantException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantAlreadyRegisteredException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class TenantManagementUseCasesTest {

  @Mock private CurrentUserPort currentUserPort;
  @Mock private PropertyPort propertyPort;
  @Mock private TenantPort tenantPort;
  @Mock private UserPort userPort;

  private User admin;
  private User tenantUser;
  private Property tower;
  private Tenant tenant;
  private AdministeredPropertyFinder finder;
  private PropertyTenants propertyTenants;

  @BeforeEach
  void setUp() {
    admin = UserFixtures.admin();
    tenantUser = UserFixtures.tenant();
    tower = Property.create("Tower", "Main St 1", "Downtown", admin.getId(), null);
    tenant =
        Tenant.createTenant(
            tower.getId(), tenantUser.getId(), true, LocalDate.of(2026, 1, 1), null, "12345678",
            TypeIdentifierDocument.NATIONAL_ID);
    finder = new AdministeredPropertyFinder(propertyPort);
    propertyTenants = new PropertyTenants(tenantPort, userPort);
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    lenient().when(propertyPort.findById(tower.getId())).thenReturn(Mono.just(tower));
    lenient().when(tenantPort.findByPropertyId(tower.getId())).thenReturn(Flux.just(tenant));
    lenient().when(tenantPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));
    lenient().when(userPort.findById(tenantUser.getId())).thenReturn(Mono.just(tenantUser));
    lenient().when(tenantPort.findActiveByPropertyIdAndDocument(any(), any(), any())).thenReturn(Flux.empty());
    lenient().when(tenantPort.save(any(Tenant.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  private UpdateTenantCommand update(String number, LocalDate moveOut) {
    return new UpdateTenantCommand(
        tower.getId(), tenant.getId(), TypeIdentifierDocument.PASSPORT, number, LocalDate.of(2026, 2, 1), moveOut);
  }

  @Test
  void theListShowsTheTenantsOfMyPropertyWithTheirAccount() {
    // when / then
    StepVerifier.create(new ListTenantsUseCaseImpl(currentUserPort, finder, tenantPort, propertyTenants)
            .execute(tower.getId()))
        .assertNext(details -> assertAll(
            () -> assertEquals(tenant, details.tenant()),
            () -> assertEquals("ana", details.user().getUserName())))
        .verifyComplete();
  }

  @Test
  void anotherAdminsPropertyIsNotFoundForListGetAndUpdate() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.tenant()));

    // when / then
    StepVerifier.create(new ListTenantsUseCaseImpl(currentUserPort, finder, tenantPort, propertyTenants)
            .execute(tower.getId()))
        .verifyError(PropertyNotFoundException.class);
    StepVerifier.create(new GetTenantUseCaseImpl(currentUserPort, finder, propertyTenants)
            .execute(tower.getId(), tenant.getId()))
        .verifyError(PropertyNotFoundException.class);
    StepVerifier.create(new UpdateTenantUseCaseImpl(currentUserPort, finder, propertyTenants, tenantPort)
            .execute(update("X1", null)))
        .verifyError(PropertyNotFoundException.class);
    verify(tenantPort, never()).save(any());
  }

  @Test
  void aTenantOfAnotherPropertyIsNotFound() {
    // given
    var other = Tenant.createTenant(
        new Id("another-property"), tenantUser.getId(), true, LocalDate.of(2026, 1, 1), null, "999",
        TypeIdentifierDocument.PASSPORT);
    when(tenantPort.findById(other.getId())).thenReturn(Mono.just(other));

    // when / then
    StepVerifier.create(new GetTenantUseCaseImpl(currentUserPort, finder, propertyTenants)
            .execute(tower.getId(), other.getId()))
        .verifyError(TenantNotFoundException.class);
    StepVerifier.create(new UpdateTenantUseCaseImpl(currentUserPort, finder, propertyTenants, tenantPort)
            .execute(new UpdateTenantCommand(
                tower.getId(), other.getId(), TypeIdentifierDocument.PASSPORT, "1", LocalDate.of(2026, 1, 1), null)))
        .verifyError(TenantNotFoundException.class);
    verify(tenantPort, never()).save(any());
  }

  @Test
  void anEditOfTheDocumentAndDatesIsSaved() {
    // when / then
    StepVerifier.create(new UpdateTenantUseCaseImpl(currentUserPort, finder, propertyTenants, tenantPort)
            .execute(update(" P-777 ", LocalDate.of(2026, 12, 31))))
        .assertNext(details -> assertAll(
            () -> assertEquals(TypeIdentifierDocument.PASSPORT, details.tenant().getIdentifierDocumentType()),
            () -> assertEquals("P-777", details.tenant().getIdentifierDocumentNumber()),
            () -> assertEquals(LocalDate.of(2026, 2, 1), details.tenant().getMoveInDate()),
            () -> assertEquals(LocalDate.of(2026, 12, 31), details.tenant().getMoveOutDate())))
        .verifyComplete();
    verify(tenantPort).save(tenant);
  }

  @Test
  void anEditToTheDocumentOfAnotherActiveTenantIsRejected() {
    // given
    var other = Tenant.createTenant(
        tower.getId(), new Id("user-2"), true, LocalDate.of(2026, 1, 1), null, "P-777", TypeIdentifierDocument.PASSPORT);
    when(tenantPort.findActiveByPropertyIdAndDocument(tower.getId(), TypeIdentifierDocument.PASSPORT, "P-777"))
        .thenReturn(Flux.just(other));

    // when / then
    StepVerifier.create(new UpdateTenantUseCaseImpl(currentUserPort, finder, propertyTenants, tenantPort)
            .execute(update("P-777", null)))
        .verifyError(TenantAlreadyRegisteredException.class);
    verify(tenantPort, never()).save(any());
  }

  @Test
  void aTenantKeepsItsOwnDocumentAndAnInvalidEditSavesNothing() {
    // given
    when(tenantPort.findActiveByPropertyIdAndDocument(tower.getId(), TypeIdentifierDocument.PASSPORT, "P-777"))
        .thenReturn(Flux.just(tenant));
    var useCase = new UpdateTenantUseCaseImpl(currentUserPort, finder, propertyTenants, tenantPort);

    // when / then
    StepVerifier.create(useCase.execute(update("P-777", null))).expectNextCount(1).verifyComplete();
    StepVerifier.create(useCase.execute(update("P-777", LocalDate.of(2026, 1, 1))))
        .verifyError(InvalidTenantException.class);
    verify(tenantPort).save(tenant);
  }
}
