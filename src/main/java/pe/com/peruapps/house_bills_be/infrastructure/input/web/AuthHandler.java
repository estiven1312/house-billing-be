package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import pe.com.peruapps.house_bills_be.application.command.LoginCommand;
import pe.com.peruapps.house_bills_be.application.command.LogoutCommand;
import pe.com.peruapps.house_bills_be.application.command.RefreshSessionCommand;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.application.use_case.LoginUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.LogoutUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.RefreshSessionUseCase;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.LoginRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.RefreshTokenRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.TokenResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class AuthHandler {

  private static final String BEARER = "Bearer";

  private final RequestValidator requestValidator;
  private final LoginUseCase loginUseCase;
  private final RefreshSessionUseCase refreshSessionUseCase;
  private final LogoutUseCase logoutUseCase;

  public Mono<ServerResponse> login(ServerRequest request) {
    return requestValidator
        .body(request, LoginRequest.class)
        .map(body -> new LoginCommand(body.username(), body.password()))
        .flatMap(loginUseCase::execute)
        .flatMap(this::tokenResponse);
  }

  public Mono<ServerResponse> refresh(ServerRequest request) {
    return requestValidator
        .body(request, RefreshTokenRequest.class)
        .map(body -> new RefreshSessionCommand(body.refreshToken()))
        .flatMap(refreshSessionUseCase::execute)
        .flatMap(this::tokenResponse);
  }

  public Mono<ServerResponse> logout(ServerRequest request) {
    return requestValidator
        .body(request, RefreshTokenRequest.class)
        .map(body -> new LogoutCommand(body.refreshToken()))
        .flatMap(logoutUseCase::execute)
        .then(Mono.defer(() -> ServerResponse.noContent().build()));
  }

  private Mono<ServerResponse> tokenResponse(AuthTokens tokens) {
    return ServerResponse.ok()
        .contentType(MediaType.APPLICATION_JSON)
        .cacheControl(CacheControl.noStore())
        .bodyValue(
            new TokenResponse(
                tokens.accessToken(),
                BEARER,
                tokens.accessTokenExpiresAt(),
                tokens.refreshToken(),
                tokens.refreshTokenExpiresAt()));
  }
}
