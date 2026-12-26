package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import pe.com.peruapps.house_bills_be.application.command.RegisterPaymentCommand;
import pe.com.peruapps.house_bills_be.application.use_case.GetPaymentProofUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterPaymentUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPaymentProofException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PaymentProof;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.PaymentResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class PaymentHandler {

  private static final String FILE_PART = "file";

  private final RegisterPaymentUseCase registerPaymentUseCase;
  private final GetPaymentProofUseCase getPaymentProofUseCase;

  /** Marks the month paid; a multipart {@code file} part, when sent, is the proof. */
  public Mono<ServerResponse> registerPayment(ServerRequest request) {
    return Mono.fromCallable(() -> tenantBillMonthlyId(request))
        .flatMap(
            tenantBillMonthlyId ->
                readProof(request)
                    .map(Optional::of)
                    .defaultIfEmpty(Optional.empty())
                    .map(proof -> new RegisterPaymentCommand(tenantBillMonthlyId, proof)))
        .flatMap(registerPaymentUseCase::execute)
        .flatMap(
            bill ->
                ServerResponse.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(toResponse(bill)));
  }

  /** Returns the proof inline, with the type detected when it was uploaded. */
  public Mono<ServerResponse> paymentProof(ServerRequest request) {
    return Mono.fromCallable(() -> tenantBillMonthlyId(request))
        .flatMap(getPaymentProofUseCase::execute)
        .flatMap(
            file ->
                ServerResponse.ok()
                    .contentType(MediaType.parseMediaType(file.contentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, inline(file))
                    .bodyValue(file.content()));
  }

  private Id tenantBillMonthlyId(ServerRequest request) {
    return new Id(request.pathVariable("tenantBillMonthlyId"));
  }

  private Mono<PaymentProof> readProof(ServerRequest request) {
    boolean multipart =
        request
            .headers()
            .contentType()
            .filter(MediaType.MULTIPART_FORM_DATA::isCompatibleWith)
            .isPresent();
    if (!multipart) {
      return Mono.empty();
    }
    return request
        .multipartData()
        .flatMap(parts -> Mono.justOrEmpty(parts.getFirst(FILE_PART)))
        .flatMap(
            part ->
                part instanceof FilePart file
                    ? toProof(file)
                    : Mono.error(new InvalidPaymentProofException("The 'file' part must be a file")));
  }

  private Mono<PaymentProof> toProof(FilePart file) {
    return DataBufferUtils.join(file.content(), PaymentProof.MAX_SIZE_BYTES)
        .onErrorMap(
            DataBufferLimitException.class,
            _ -> new InvalidPaymentProofException("The payment proof file is larger than 10 MB"))
        .map(this::toBytes)
        .defaultIfEmpty(new byte[0])
        .map(content -> PaymentProof.of(file.filename(), content));
  }

  private byte[] toBytes(DataBuffer buffer) {
    try {
      byte[] bytes = new byte[buffer.readableByteCount()];
      buffer.read(bytes);
      return bytes;
    } finally {
      DataBufferUtils.release(buffer);
    }
  }

  private String inline(StoredFile file) {
    return ContentDisposition.inline()
        .filename(file.fileName(), StandardCharsets.UTF_8)
        .build()
        .toString();
  }

  private PaymentResponse toResponse(TenantBillMonthly bill) {
    return new PaymentResponse(
        bill.getId().value(), bill.isPaid(), bill.getPaidAt(), bill.getPaymentBillFileId() != null);
  }
}
