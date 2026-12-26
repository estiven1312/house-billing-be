package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class PropertyRouter {

  static final String PROPERTIES_PATH = "/api/v1/properties";
  static final String PROPERTY_PATH = PROPERTIES_PATH + "/{propertyId}";

  @Bean
  public RouterFunction<ServerResponse> propertyRoutes(
      PropertyHandler propertyHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .POST(PROPERTIES_PATH, propertyHandler::create)
        .GET(PROPERTIES_PATH, propertyHandler::list)
        .GET(PROPERTY_PATH, propertyHandler::get)
        .PUT(PROPERTY_PATH, propertyHandler::update)
        .DELETE(PROPERTY_PATH, propertyHandler::delete)
        .POST(PROPERTY_PATH + "/deactivation", propertyHandler::deactivate)
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
