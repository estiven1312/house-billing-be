package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.codec.HttpMessageWriter;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.reactive.result.view.ViewResolver;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Answers requests rejected by the security filter chain (missing or invalid token, wrong role)
 * with the same problem bodies as {@link ErrorResponseMapper} uses for every other error.
 */
@Component
@RequiredArgsConstructor
public class SecurityProblemHandler
    implements ServerAuthenticationEntryPoint, ServerAccessDeniedHandler {

  private static final String BEARER_CHALLENGE = "Bearer";

  private final ErrorResponseMapper errorResponseMapper;
  private final ServerCodecConfigurer codecConfigurer;

  @Override
  public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException error) {
    exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, BEARER_CHALLENGE);
    return write(exchange, error);
  }

  @Override
  public Mono<Void> handle(ServerWebExchange exchange, AccessDeniedException error) {
    return write(exchange, error);
  }

  private Mono<Void> write(ServerWebExchange exchange, Throwable error) {
    var request = ServerRequest.create(exchange, codecConfigurer.getReaders());
    return errorResponseMapper
        .toResponse(error, request)
        .flatMap(response -> response.writeTo(exchange, new CodecContext()));
  }

  private class CodecContext implements ServerResponse.Context {
    @Override
    public List<HttpMessageWriter<?>> messageWriters() {
      return codecConfigurer.getWriters();
    }

    @Override
    public List<ViewResolver> viewResolvers() {
      return List.of();
    }
  }
}
