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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.CreatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.query.SearchPropertyQuery;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPropertyException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class PropertyManagementUseCasesTest {

  private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

  @Mock private CurrentUserPort currentUserPort;
  @Mock private PropertyPort propertyPort;

  private User admin;
  private Property tower;
  private AdministeredPropertyFinder finder;

  @BeforeEach
  void setUp() {
    admin = UserFixtures.admin();
    tower = Property.create("Tower", "Main St 1", "Downtown", admin.getId(), null);
    finder = new AdministeredPropertyFinder(propertyPort);
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    lenient().when(propertyPort.findById(tower.getId())).thenReturn(Mono.just(tower));
    lenient().when(propertyPort.save(any(Property.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  @Test
  void aCreatedPropertyBelongsToTheCurrentAdmin() {
    // when / then
    StepVerifier.create(new CreatePropertyUseCaseImpl(propertyPort, currentUserPort)
            .execute(new CreatePropertyCommand("Tower", "Main St 1", "Downtown")))
        .assertNext(property -> assertAll(
            () -> assertEquals(admin.getId(), property.getAdminId()),
            () -> assertEquals("Tower", property.getName()),
            () -> assertTrue(property.getActive())))
        .verifyComplete();
  }

  @Test
  void anInvalidPropertyIsRejectedAndNotSaved() {
    // when / then
    StepVerifier.create(new CreatePropertyUseCaseImpl(propertyPort, currentUserPort)
            .execute(new CreatePropertyCommand("Tower", "", "Downtown")))
        .verifyErrorMessage("The property address is required");
    verify(propertyPort, never()).save(any());
  }

  @Test
  void theListSearchesOnlyMyPropertiesAndPassesTheDeletedFilter() {
    // given
    when(propertyPort.search("tow", admin.getId(), true, true)).thenReturn(Flux.just(tower));

    // when / then
    StepVerifier.create(new SearchPropertyUseCaseImpl(propertyPort, currentUserPort)
            .search(new SearchPropertyQuery("tow", null, true)))
        .expectNext(tower)
        .verifyComplete();
  }

  @Test
  void aDeletedPropertyOfMineCanStillBeRead() {
    // given
    tower.delete(admin.getId(), NOW);

    // when / then
    StepVerifier.create(new GetPropertyUseCaseImpl(currentUserPort, finder).execute(tower.getId()))
        .assertNext(property -> assertTrue(property.isDeleted()))
        .verifyComplete();
  }

  @Test
  void anotherAdminsPropertyIsNotFoundForEveryOperation() {
    // given
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(UserFixtures.tenant()));
    var id = tower.getId();

    // when / then
    StepVerifier.create(new GetPropertyUseCaseImpl(currentUserPort, finder).execute(id))
        .verifyError(PropertyNotFoundException.class);
    StepVerifier.create(new UpdatePropertyUseCaseImpl(currentUserPort, finder, propertyPort)
            .execute(new UpdatePropertyCommand(id, "Tower B", "Main St 2", "")))
        .verifyError(PropertyNotFoundException.class);
    StepVerifier.create(new DeactivatePropertyUseCaseImpl(currentUserPort, finder, propertyPort).execute(id))
        .verifyError(PropertyNotFoundException.class);
    StepVerifier.create(deleteUseCase().execute(id)).verifyError(PropertyNotFoundException.class);
    verify(propertyPort, never()).save(any());
  }

  @Test
  void anEditIsSavedAndAnInvalidOneSavesNothing() {
    // given
    var useCase = new UpdatePropertyUseCaseImpl(currentUserPort, finder, propertyPort);

    // when / then
    StepVerifier.create(useCase.execute(new UpdatePropertyCommand(tower.getId(), "Tower", "", "x")))
        .verifyError(InvalidPropertyException.class);
    verify(propertyPort, never()).save(any());
    StepVerifier.create(useCase.execute(new UpdatePropertyCommand(tower.getId(), "Tower B", "Main St 2", "Uptown")))
        .assertNext(property -> assertAll(
            () -> assertEquals("Tower B", property.getName()),
            () -> assertEquals("Main St 2", property.getAddress())))
        .verifyComplete();
  }

  @Test
  void aDeletedPropertyCannotBeEditedDeactivatedOrDeletedAgain() {
    // given
    tower.delete(admin.getId(), NOW);

    // when / then
    StepVerifier.create(new UpdatePropertyUseCaseImpl(currentUserPort, finder, propertyPort)
            .execute(new UpdatePropertyCommand(tower.getId(), "Tower B", "Main St 2", "")))
        .verifyError(PropertyNotFoundException.class);
    StepVerifier.create(new DeactivatePropertyUseCaseImpl(currentUserPort, finder, propertyPort).execute(tower.getId()))
        .verifyError(PropertyNotFoundException.class);
    StepVerifier.create(deleteUseCase().execute(tower.getId())).verifyError(PropertyNotFoundException.class);
    verify(propertyPort, never()).save(any());
  }

  @Test
  void aDeactivatedPropertyIsSavedInactive() {
    StepVerifier.create(new DeactivatePropertyUseCaseImpl(currentUserPort, finder, propertyPort).execute(tower.getId()))
        .assertNext(property -> assertFalse(property.getActive()))
        .verifyComplete();
  }

  @Test
  void deletingKeepsThePropertyWithWhoAndWhen() {
    // when
    StepVerifier.create(deleteUseCase().execute(tower.getId())).verifyComplete();

    // then
    var saved = ArgumentCaptor.forClass(Property.class);
    verify(propertyPort).save(saved.capture());
    assertAll(
        () -> assertEquals(Optional.of(NOW), saved.getValue().getDeletedAt()),
        () -> assertEquals(Optional.of(admin.getId()), saved.getValue().getDeletedBy()),
        () -> assertEquals("Tower", saved.getValue().getName()));
  }

  private DeletePropertyUseCaseImpl deleteUseCase() {
    return new DeletePropertyUseCaseImpl(currentUserPort, finder, propertyPort, Clock.fixed(NOW, ZoneOffset.UTC));
  }
}
