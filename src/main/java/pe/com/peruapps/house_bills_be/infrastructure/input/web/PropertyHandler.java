package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import pe.com.peruapps.house_bills_be.application.command.CreatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdatePropertyCommand;
import pe.com.peruapps.house_bills_be.application.query.SearchPropertyQuery;
import pe.com.peruapps.house_bills_be.application.use_case.CreatePropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.DeactivatePropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.DeletePropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.GetPropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.SearchPropertyUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.UpdatePropertyUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.PropertyRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.PropertyResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class PropertyHandler {

  private final RequestValidator requestValidator;
  private final CreatePropertyUseCase createPropertyUseCase;
  private final SearchPropertyUseCase searchPropertyUseCase;
  private final GetPropertyUseCase getPropertyUseCase;
  private final UpdatePropertyUseCase updatePropertyUseCase;
  private final DeactivatePropertyUseCase deactivatePropertyUseCase;
  private final DeletePropertyUseCase deletePropertyUseCase;

  public Mono<ServerResponse> create(ServerRequest request) {
    return requestValidator
        .body(request, PropertyRequest.class)
        .map(body -> new CreatePropertyCommand(body.name(), body.address(), body.description()))
        .flatMap(createPropertyUseCase::execute)
        .flatMap(
            property ->
                ServerResponse.created(
                        URI.create(request.path() + "/" + property.getId().value()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(toResponse(property)));
  }

  public Mono<ServerResponse> list(ServerRequest request) {
    return Mono.fromCallable(
            () ->
                new SearchPropertyQuery(
                    request.queryParam("search").orElse(""),
                    booleanParam(request, "active", true),
                    booleanParam(request, "includeDeleted", false)))
        .flatMap(
            query ->
                searchPropertyUseCase.search(query).map(this::toResponse).collectList())
        .flatMap(
            properties ->
                ServerResponse.ok().contentType(MediaType.APPLICATION_JSON).bodyValue(properties));
  }

  public Mono<ServerResponse> get(ServerRequest request) {
    return getPropertyUseCase.execute(propertyId(request)).flatMap(this::ok);
  }

  public Mono<ServerResponse> update(ServerRequest request) {
    var propertyId = propertyId(request);
    return requestValidator
        .body(request, PropertyRequest.class)
        .map(
            body ->
                new UpdatePropertyCommand(
                    propertyId, body.name(), body.address(), body.description()))
        .flatMap(updatePropertyUseCase::execute)
        .flatMap(this::ok);
  }

  public Mono<ServerResponse> deactivate(ServerRequest request) {
    return deactivatePropertyUseCase.execute(propertyId(request)).flatMap(this::ok);
  }

  public Mono<ServerResponse> delete(ServerRequest request) {
    return deletePropertyUseCase
        .execute(propertyId(request))
        .then(ServerResponse.noContent().build());
  }

  /** Only {@code true} or {@code false}; anything else is a malformed request (400). */
  private boolean booleanParam(ServerRequest request, String name, boolean defaultValue) {
    return request
        .queryParam(name)
        .map(
            value -> {
              if (value.equalsIgnoreCase("true")) return true;
              if (value.equalsIgnoreCase("false")) return false;
              throw new IllegalArgumentException(name + " must be true or false");
            })
        .orElse(defaultValue);
  }

  private Mono<ServerResponse> ok(Property property) {
    return ServerResponse.ok()
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(toResponse(property));
  }

  private Id propertyId(ServerRequest request) {
    return new Id(request.pathVariable("propertyId"));
  }

  private PropertyResponse toResponse(Property property) {
    return new PropertyResponse(
        property.getId().value(),
        property.getName(),
        property.getAddress(),
        property.getDescription(),
        property.getAdminId().value(),
        Boolean.TRUE.equals(property.getActive()),
        property.isDeleted());
  }
}
