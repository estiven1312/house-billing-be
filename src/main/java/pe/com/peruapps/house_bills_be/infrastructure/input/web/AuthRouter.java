package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class AuthRouter {

  @Bean
  public RouterFunction<ServerResponse> authRoutes(
      AuthHandler authHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .path(
            "/api/v1/auth",
            builder ->
                builder
                    .POST("/login", authHandler::login)
                    .POST("/refresh", authHandler::refresh)
                    .POST("/logout", authHandler::logout))
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
