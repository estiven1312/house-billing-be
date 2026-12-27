package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.net.URI;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ResponseStatusException;
import pe.com.peruapps.house_bills_be.application.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException;
import pe.com.peruapps.house_bills_be.domain.exception.AccountBlockedException;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodClosedException;
import pe.com.peruapps.house_bills_be.domain.exception.ForbiddenOperationException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidCredentialsException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidHistoryRangeException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPaymentProofException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPropertyException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidReadingException;
import pe.com.peruapps.house_bills_be.domain.exception.PaymentProofNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantAlreadyRegisteredException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidTenantException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.UserAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.exception.UserNotFoundException;
import reactor.core.publisher.Mono;

/** Translates errors raised while handling a request into RFC 9457 problem responses. */
@Slf4j
@Component
public class ErrorResponseMapper {

  public Mono<ServerResponse> toResponse(Throwable error, ServerRequest request) {
    var problem =
        switch (error) {
          case RequestValidationException invalid -> {
            var detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, invalid.getMessage());
            detail.setProperty("errors", invalid.getErrors());
            yield detail;
          }
          case InvalidCredentialsException _, InvalidRefreshTokenException _ ->
              problem(HttpStatus.UNAUTHORIZED, error.getMessage());
          case AccountLockedException _ ->
              problem(HttpStatus.UNAUTHORIZED, new InvalidCredentialsException().getMessage());
          case AuthenticationException _ -> problem(HttpStatus.UNAUTHORIZED, "Authentication required");
          case AccessDeniedException _ -> problem(HttpStatus.FORBIDDEN, "Access denied");
          case AccountBlockedException _, ForbiddenOperationException _ ->
              problem(HttpStatus.FORBIDDEN, error.getMessage());
          case UserNotFoundException _,
              TenantBillNotFoundException _,
              PaymentProofNotFoundException _,
              PropertyNotFoundException _,
              TenantNotFoundException _,
              BillNotFoundException _ ->
              problem(HttpStatus.NOT_FOUND, error.getMessage());
          case InvalidPaymentProofException _, InvalidReadingException _, InvalidHistoryRangeException _, InvalidBillException _, InvalidPropertyException _, InvalidTenantException _ ->
              problem(HttpStatus.BAD_REQUEST, error.getMessage());
          case DataBufferLimitException _ -> problem(HttpStatus.BAD_REQUEST, "The request is too large");
          case UserAlreadyExistsException _, BillingPeriodClosedException _, TenantAlreadyRegisteredException _ ->
              problem(HttpStatus.CONFLICT, error.getMessage());
          case ResponseStatusException status -> problem(status.getStatusCode(), status.getReason());
          case IllegalArgumentException invalid -> {
            log.debug("Invalid argument in {} {}: {}", request.method(), request.path(), invalid.getMessage());
            yield problem(HttpStatus.BAD_REQUEST, "Invalid request");
          }
          case UnsupportedOperationException _ ->
              problem(HttpStatus.NOT_IMPLEMENTED, error.getMessage());
          default -> {
            log.error("Unexpected error handling {} {}", request.method(), request.path(), error);
            yield problem(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
          }
        };
    problem.setInstance(URI.create(request.path()));
    return ServerResponse.status(problem.getStatus())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .bodyValue(problem);
  }

  private ProblemDetail problem(HttpStatusCode status, String detail) {
    return ProblemDetail.forStatusAndDetail(status, detail);
  }
}
