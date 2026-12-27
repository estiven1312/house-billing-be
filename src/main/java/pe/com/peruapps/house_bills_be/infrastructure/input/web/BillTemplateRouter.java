package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class BillTemplateRouter {

  static final String BILLS_PATH = "/api/v1/properties/{propertyId}/bills";
  static final String BILL_PATH = BILLS_PATH + "/{billId}";

  @Bean
  public RouterFunction<ServerResponse> billTemplateRoutes(
      BillTemplateHandler billTemplateHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .POST(BILLS_PATH, billTemplateHandler::create)
        .GET(BILLS_PATH, billTemplateHandler::list)
        .GET(BILL_PATH, billTemplateHandler::get)
        .PUT(BILL_PATH, billTemplateHandler::update)
        .DELETE(BILL_PATH, billTemplateHandler::delete)
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
