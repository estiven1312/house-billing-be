package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import pe.com.peruapps.house_bills_be.application.command.RegisterTenantCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdateTenantCommand;
import pe.com.peruapps.house_bills_be.application.result.OpenPeriod;
import pe.com.peruapps.house_bills_be.application.result.RegisteredTenant;
import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.application.use_case.GetTenantUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.ListTenantsUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterTenantUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateTenantUseCase;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.OpenPeriodResponse;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.RegisterTenantRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.RegisterTenantResponse;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.TenantResponse;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.UpdateTenantRequest;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class TenantHandler {

  private final RequestValidator requestValidator;
  private final RegisterTenantUseCase registerTenantUseCase;
  private final ListTenantsUseCase listTenantsUseCase;
  private final GetTenantUseCase getTenantUseCase;
  private final UpdateTenantUseCase updateTenantUseCase;

  public Mono<ServerResponse> register(ServerRequest request) {
    var propertyId = propertyId(request);
    return requestValidator
        .body(request, RegisterTenantRequest.class)
        .map(
            body ->
                new RegisterTenantCommand(
                    propertyId,
                    body.name(),
                    body.lastName(),
                    body.email(),
                    body.phoneNumber(),
                    body.documentType(),
                    body.documentNumber(),
                    body.moveInDate(),
                    body.moveOutDate()))
        .flatMap(registerTenantUseCase::execute)
        .flatMap(
            registered ->
                ServerResponse.created(
                        URI.create(request.path() + "/" + registered.tenant().getId().value()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(toRegisterResponse(registered)));
  }

  public Mono<ServerResponse> list(ServerRequest request) {
    return listTenantsUseCase
        .execute(propertyId(request))
        .map(this::toResponse)
        .collectList()
        .flatMap(
            tenants ->
                ServerResponse.ok().contentType(MediaType.APPLICATION_JSON).bodyValue(tenants));
  }

  public Mono<ServerResponse> get(ServerRequest request) {
    return getTenantUseCase.execute(propertyId(request), tenantId(request)).flatMap(this::ok);
  }

  public Mono<ServerResponse> update(ServerRequest request) {
    var propertyId = propertyId(request);
    var tenantId = tenantId(request);
    return requestValidator
        .body(request, UpdateTenantRequest.class)
        .map(
            body ->
                new UpdateTenantCommand(
                    propertyId,
                    tenantId,
                    body.documentType(),
                    body.documentNumber(),
                    body.moveInDate(),
                    body.moveOutDate()))
        .flatMap(updateTenantUseCase::execute)
        .flatMap(this::ok);
  }

  private Mono<ServerResponse> ok(TenantDetails details) {
    return ServerResponse.ok()
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(toResponse(details));
  }

  private Id propertyId(ServerRequest request) {
    return new Id(request.pathVariable("propertyId"));
  }

  private Id tenantId(ServerRequest request) {
    return new Id(request.pathVariable("tenantId"));
  }

  private TenantResponse toResponse(TenantDetails details) {
    var tenant = details.tenant();
    var user = details.user();
    return new TenantResponse(
        tenant.getId().value(),
        tenant.getPropertyId().value(),
        user.getId().value(),
        user.getUserName(),
        user.getName(),
        user.getLastName(),
        user.getEmail().value(),
        user.getPhoneNumber().value(),
        tenant.getIdentifierDocumentType(),
        tenant.getIdentifierDocumentNumber(),
        tenant.getMoveInDate(),
        tenant.getMoveOutDate(),
        Boolean.TRUE.equals(tenant.getIsActive()));
  }

  private RegisterTenantResponse toRegisterResponse(RegisteredTenant registered) {
    var tenant = registered.tenant();
    var user = registered.user();
    return new RegisterTenantResponse(
        tenant.getId().value(),
        tenant.getPropertyId().value(),
        user.getId().value(),
        user.getUserName(),
        registered.initialPassword(),
        user.getName(),
        user.getLastName(),
        user.getEmail().value(),
        user.getPhoneNumber().value(),
        tenant.getIdentifierDocumentType(),
        tenant.getIdentifierDocumentNumber(),
        tenant.getMoveInDate(),
        tenant.getMoveOutDate(),
        Boolean.TRUE.equals(tenant.getIsActive()),
        registered.openPeriodsWithoutTenant().stream().map(this::toResponse).toList());
  }

  private OpenPeriodResponse toResponse(OpenPeriod period) {
    return new OpenPeriodResponse(
        period.billingPeriodId().value(), period.billName(), period.billingPeriod().toString());
  }
}
