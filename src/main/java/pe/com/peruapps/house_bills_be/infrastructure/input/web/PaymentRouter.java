package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class PaymentRouter {

  static final String MY_PAYMENT_PATH = "/api/v1/me/bills/{tenantBillMonthlyId}/payment";
  static final String PAYMENT_PROOF_PATH = "/api/v1/tenant-bills/{tenantBillMonthlyId}/payment-proof";

  @Bean
  public RouterFunction<ServerResponse> paymentRoutes(
      PaymentHandler paymentHandler, ErrorResponseMapper errorResponseMapper) {
    return RouterFunctions.route()
        .POST(MY_PAYMENT_PATH, paymentHandler::registerPayment)
        .GET(PAYMENT_PROOF_PATH, paymentHandler::paymentProof)
        .onError(Throwable.class, errorResponseMapper::toResponse)
        .build();
  }
}
