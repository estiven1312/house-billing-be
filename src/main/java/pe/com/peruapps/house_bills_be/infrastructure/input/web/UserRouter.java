package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class UserRouter {

  static final String USERS_PATH = "/api/v1/users";

  @Bean
  public RouterFunction<ServerResponse> userRoutes(
      UserHandler userHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .path(
            USERS_PATH,
            builder ->
                builder
                    .POST("", userHandler::create)
                    .PATCH("/{id}/status", userHandler::changeStatus))
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
