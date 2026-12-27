package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import pe.com.peruapps.house_bills_be.application.command.BillItemCommand;
import pe.com.peruapps.house_bills_be.application.command.CreateBillCommand;
import pe.com.peruapps.house_bills_be.application.command.UpdateBillCommand;
import pe.com.peruapps.house_bills_be.application.use_case.CreateBillUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.DeleteBillUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.GetBillUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.ListBillsUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.UpdateBillUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.BillTemplateRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.BillTemplateResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class BillTemplateHandler {

  private final RequestValidator requestValidator;
  private final QueryParameters queryParameters;
  private final CreateBillUseCase createBillUseCase;
  private final ListBillsUseCase listBillsUseCase;
  private final GetBillUseCase getBillUseCase;
  private final UpdateBillUseCase updateBillUseCase;
  private final DeleteBillUseCase deleteBillUseCase;

  public Mono<ServerResponse> create(ServerRequest request) {
    var propertyId = propertyId(request);
    return requestValidator
        .body(request, BillTemplateRequest.class)
        .map(
            body ->
                new CreateBillCommand(
                    propertyId, body.name(), body.description(), type(body), items(body)))
        .flatMap(createBillUseCase::execute)
        .flatMap(
            bill ->
                ServerResponse.created(
                        URI.create(
                            request.path() + "/" + bill.getId().value()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(toResponse(bill, List.of())));
  }

  public Mono<ServerResponse> list(ServerRequest request) {
    return Mono.fromCallable(() -> queryParameters.booleanOf(request, "includeDeleted", false))
        .flatMapMany(includeDeleted -> listBillsUseCase.execute(propertyId(request), includeDeleted))
        .map(bill -> toResponse(bill, List.of()))
        .collectList()
        .flatMap(bills -> ServerResponse.ok().contentType(MediaType.APPLICATION_JSON).bodyValue(bills));
  }

  public Mono<ServerResponse> get(ServerRequest request) {
    return getBillUseCase
        .execute(propertyId(request), billId(request))
        .flatMap(bill -> ok(toResponse(bill, List.of())));
  }

  public Mono<ServerResponse> update(ServerRequest request) {
    var propertyId = propertyId(request);
    var billId = billId(request);
    return requestValidator
        .body(request, BillTemplateRequest.class)
        .map(
            body ->
                new UpdateBillCommand(
                    propertyId,
                    billId,
                    body.name(),
                    body.description(),
                    type(body),
                    items(body),
                    Boolean.TRUE.equals(body.applyToOpenPeriods())))
        .flatMap(updateBillUseCase::execute)
        .flatMap(result -> ok(toResponse(result.bill(), result.updatedPeriods())));
  }

  public Mono<ServerResponse> delete(ServerRequest request) {
    return deleteBillUseCase
        .execute(propertyId(request), billId(request))
        .then(ServerResponse.noContent().build());
  }

  private Mono<ServerResponse> ok(BillTemplateResponse body) {
    return ServerResponse.ok().contentType(MediaType.APPLICATION_JSON).bodyValue(body);
  }

  private Id propertyId(ServerRequest request) {
    return new Id(request.pathVariable("propertyId"));
  }

  private Id billId(ServerRequest request) {
    return new Id(request.pathVariable("billId"));
  }

  private BillType type(BillTemplateRequest body) {
    var type = body.type();
    return new BillType(type.label(), type.description(), type.unit());
  }

  private List<BillItemCommand> items(BillTemplateRequest body) {
    return body.items().stream()
        .map(
            item ->
                new BillItemCommand(
                    Optional.ofNullable(item.id()).filter(id -> !id.isBlank()).map(Id::new),
                    item.description(),
                    item.label(),
                    item.chargeType(),
                    item.feeMode(),
                    item.feeAmount() == null ? null : new BigDecimal(item.feeAmount())))
        .toList();
  }

  private BillTemplateResponse toResponse(Bill bill, List<BillMonthly> updatedPeriods) {
    var type = bill.getType();
    return new BillTemplateResponse(
        bill.getId().value(),
        bill.getPropertyId().value(),
        bill.getName(),
        bill.getDescription(),
        new BillTemplateResponse.Type(type.label(), type.description(), type.unit()),
        bill.getStructureOfItems().stream()
            .map(
                item ->
                    new BillTemplateResponse.Item(
                        item.getId().value(),
                        item.getLabel(),
                        item.getDescription(),
                        item.getChargeType().name(),
                        item.getFeeMode().name(),
                        item.getFeeAmount().toPlainString()))
            .toList(),
        updatedPeriods.stream()
            .map(
                period ->
                    new BillTemplateResponse.UpdatedPeriod(
                        period.getId().value(), period.getBillingPeriod().toString()))
            .toList(),
        bill.isDeleted());
  }
}
