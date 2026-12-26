package pe.com.peruapps.house_bills_be.application.service;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.command.RegisterTenantCommand;
import pe.com.peruapps.house_bills_be.application.port.PasswordGeneratorPort;
import pe.com.peruapps.house_bills_be.application.result.OpenPeriod;
import pe.com.peruapps.house_bills_be.application.result.RegisteredTenant;
import pe.com.peruapps.house_bills_be.application.use_case.CreateUserUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterTenantUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidTenantException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;
import reactor.core.publisher.Mono;

/**
 * Business rules (backlog feature 22): every registration creates a new TENANT account, one per
 * property, with a generated username and password. Everything is validated before the account
 * exists; there are no MongoDB transactions, so an account whose tenant cannot be saved is
 * deleted again. Nobody is added to an open billing period.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterTenantUseCaseImpl implements RegisterTenantUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final PropertyTenants propertyTenants;
  private final OpenPeriodsFinder openPeriodsFinder;
  private final CreateUserUseCase createUserUseCase;
  private final PasswordGeneratorPort passwordGeneratorPort;
  private final TenantPort tenantPort;
  private final UserPort userPort;

  @Override
  public Mono<RegisteredTenant> execute(RegisterTenantCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(admin -> administeredPropertyFinder.find(command.propertyId(), admin.getId()))
        .flatMap(property -> validated(command, property))
        .flatMap(property -> register(command, property));
  }

  private Mono<Property> validated(RegisterTenantCommand command, Property property) {
    return Mono.fromRunnable(() -> validateFields(command))
        .then(
            propertyTenants.ensureDocumentIsFree(
                property.getId(), command.documentType(), command.documentNumber(), null))
        .thenReturn(property);
  }

  private void validateFields(RegisterTenantCommand command) {
    if (isBlank(command.name())) throw new InvalidTenantException("The tenant name is required");
    if (isBlank(command.lastName()))
      throw new InvalidTenantException("The tenant last name is required");
    new Email(command.email());
    new PhoneNumber(command.phoneNumber());
    Tenant.requireValid(
        command.documentType(),
        command.documentNumber(),
        command.moveInDate(),
        command.moveOutDate());
  }

  private boolean isBlank(String text) {
    return text == null || text.isBlank();
  }

  private Mono<RegisteredTenant> register(RegisterTenantCommand command, Property property) {
    return openPeriodsFinder
        .find(property.getId())
        .collectList()
        .flatMap(openPeriods -> createAccountAndTenant(command, property, openPeriods));
  }

  private Mono<RegisteredTenant> createAccountAndTenant(
      RegisterTenantCommand command, Property property, List<OpenPeriod> openPeriods) {
    String password = passwordGeneratorPort.generate();
    return createUserUseCase
        .execute(
            new CreateUserCommand(
                command.name(),
                command.lastName(),
                command.email(),
                Optional.empty(),
                command.phoneNumber(),
                password,
                Role.TENANT,
                Optional.of(property.getId())))
        .flatMap(
            user ->
                saveTenant(command, property, user)
                    .map(tenant -> new RegisteredTenant(tenant, user, password, openPeriods)));
  }

  /**
   * Compensation: an account without a tenant is removed, on an error (which survives) and when the
   * subscriber cancels before the tenant is saved.
   */
  private Mono<Tenant> saveTenant(RegisterTenantCommand command, Property property, User user) {
    return Mono.fromCallable(
            () ->
                Tenant.createTenant(
                    property.getId(),
                    user.getId(),
                    true,
                    command.moveInDate(),
                    command.moveOutDate(),
                    command.documentNumber(),
                    command.documentType()))
        .flatMap(tenantPort::save)
        .onErrorResume(error -> deleteAccount(user).then(Mono.error(error)))
        .doOnCancel(() -> deleteAccount(user).subscribe());
  }

  private Mono<Void> deleteAccount(User user) {
    return userPort
        .deleteById(user.getId())
        .onErrorResume(
            deleteError -> {
              log.error("Could not delete the account {} of an unsaved tenant", user.getId().value(), deleteError);
              return Mono.empty();
            });
  }
}
