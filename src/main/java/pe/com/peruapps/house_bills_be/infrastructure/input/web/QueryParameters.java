package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;

@Component
public class QueryParameters {

  /** Only {@code true} or {@code false}; anything else is a malformed request (400). */
  public boolean booleanOf(ServerRequest request, String name, boolean defaultValue) {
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
}
