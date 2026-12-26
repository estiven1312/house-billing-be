package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class HistoryRouter {

  static final String MY_HISTORY_PATH = "/api/v1/me/bills/history";

  @Bean
  public RouterFunction<ServerResponse> historyRoutes(
      HistoryHandler historyHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .GET(MY_HISTORY_PATH, historyHandler::download)
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
