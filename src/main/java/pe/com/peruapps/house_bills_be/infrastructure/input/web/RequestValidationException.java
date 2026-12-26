package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.util.Map;
import lombok.Getter;

/** A request body that breaks its constraints; maps field name to message. */
@Getter
public class RequestValidationException extends RuntimeException {

  private final Map<String, String> errors;

  public RequestValidationException(Map<String, String> errors) {
    super("Request is invalid");
    this.errors = Map.copyOf(errors);
  }
}
