package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class TenantRouter {

  static final String TENANTS_PATH = PropertyRouter.PROPERTY_PATH + "/tenants";
  static final String TENANT_PATH = TENANTS_PATH + "/{tenantId}";

  @Bean
  public RouterFunction<ServerResponse> tenantRoutes(
      TenantHandler tenantHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .POST(TENANTS_PATH, tenantHandler::register)
        .GET(TENANTS_PATH, tenantHandler::list)
        .GET(TENANT_PATH, tenantHandler::get)
        .PUT(TENANT_PATH, tenantHandler::update)
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
