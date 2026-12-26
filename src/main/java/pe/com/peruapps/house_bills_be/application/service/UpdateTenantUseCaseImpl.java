package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.UpdateTenantCommand;
import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateTenantUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import reactor.core.publisher.Mono;

/**
 * Business rule: an admin edits the document and dates of a tenant of their own, not deleted
 * property; the document may not be another active tenant's of the same property.
 */
@Service
@RequiredArgsConstructor
public class UpdateTenantUseCaseImpl implements UpdateTenantUseCase {

  private final CurrentUserPort currentUserPort;
  private final AdministeredPropertyFinder administeredPropertyFinder;
  private final PropertyTenants propertyTenants;
  private final TenantPort tenantPort;

  @Override
  public Mono<TenantDetails> execute(UpdateTenantCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(admin -> administeredPropertyFinder.find(command.propertyId(), admin.getId()))
        .flatMap(property -> propertyTenants.find(property.getId(), command.tenantId()))
        .flatMap(tenant -> update(tenant, command))
        .flatMap(tenantPort::save)
        .flatMap(propertyTenants::details);
  }

  private Mono<Tenant> update(Tenant tenant, UpdateTenantCommand command) {
    return Mono.fromRunnable(
            () ->
                Tenant.requireValid(
                    command.documentType(),
                    command.documentNumber(),
                    command.moveInDate(),
                    command.moveOutDate()))
        .then(
            propertyTenants.ensureDocumentIsFree(
                command.propertyId(), command.documentType(), command.documentNumber(), tenant.getId()))
        .then(
            Mono.fromSupplier(
                () -> {
                  tenant.update(
                      command.documentType(),
                      command.documentNumber(),
                      command.moveInDate(),
                      command.moveOutDate());
                  return tenant;
                }));
  }
}
