package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import pe.com.peruapps.house_bills_be.application.command.RegisterReadingCommand;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterReadingUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.ReadingRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.ReadingResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class ReadingHandler {

  private final RequestValidator requestValidator;
  private final RegisterReadingUseCase registerReadingUseCase;

  /** Saves the logged-in tenant's current reading for one of their bills. */
  public Mono<ServerResponse> registerReading(ServerRequest request) {
    var tenantBillMonthlyId = new Id(request.pathVariable("tenantBillMonthlyId"));
    return requestValidator
        .body(request, ReadingRequest.class)
        .map(body -> new RegisterReadingCommand(tenantBillMonthlyId, new BigDecimal(body.reading())))
        .flatMap(registerReadingUseCase::execute)
        .flatMap(
            bill ->
                ServerResponse.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(toResponse(bill)));
  }

  private ReadingResponse toResponse(TenantBillMonthly bill) {
    boolean sent = bill.getStatus() == TenantBillStatus.FULFILLED;
    return new ReadingResponse(
        bill.getId().value(),
        bill.getLastMonthMeasure().toPlainString(),
        bill.getPreviousReadingSource().name(),
        sent ? bill.getCurrentMonthMeasure().toPlainString() : null,
        sent ? bill.getConsumption().toPlainString() : null,
        status(bill, sent));
  }

  private String status(TenantBillMonthly bill, boolean sent) {
    if (!sent) {
      return "MISSING";
    }
    return bill.isReadingInconsistent() ? "INCONSISTENT" : "SENT";
  }
}
