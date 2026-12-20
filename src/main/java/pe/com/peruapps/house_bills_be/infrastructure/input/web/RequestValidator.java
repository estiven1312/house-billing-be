package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import reactor.core.publisher.Mono;

/** Functional endpoints have no @Valid: bodies are read and validated explicitly here. */
@Component
@RequiredArgsConstructor
public class RequestValidator {

  private final Validator validator;

  public <T> Mono<T> body(ServerRequest request, Class<T> type) {
    return request
        .bodyToMono(type)
        .switchIfEmpty(
            Mono.error(() -> new RequestValidationException(Map.of("body", "must not be empty"))))
        .flatMap(this::validate);
  }

  private <T> Mono<T> validate(T body) {
    var violations = validator.validate(body);
    if (violations.isEmpty()) {
      return Mono.just(body);
    }
    Map<String, String> errors =
        violations.stream()
            .collect(
                Collectors.toMap(
                    violation -> violation.getPropertyPath().toString(),
                    ConstraintViolation::getMessage,
                    (first, second) -> first,
                    TreeMap::new));
    return Mono.error(new RequestValidationException(errors));
  }
}
