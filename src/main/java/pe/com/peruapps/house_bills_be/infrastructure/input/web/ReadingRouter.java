package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class ReadingRouter {

  static final String MY_READING_PATH = "/api/v1/me/bills/{tenantBillMonthlyId}/reading";

  @Bean
  public RouterFunction<ServerResponse> readingRoutes(
      ReadingHandler readingHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .PUT(MY_READING_PATH, readingHandler::registerReading)
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
