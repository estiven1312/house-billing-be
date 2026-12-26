package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import pe.com.peruapps.house_bills_be.application.command.RegisterPaymentCommand;
import pe.com.peruapps.house_bills_be.application.use_case.GetPaymentProofUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterPaymentUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.PaymentProofNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PaymentProof;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class PaymentApiTest {

  private static final byte[] PDF = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};
  private static final Instant PAID_AT = Instant.parse("2027-01-05T10:00:00Z");

  @Autowired private ApplicationContext context;
  @Autowired private JwtEncoder jwtEncoder;

  @MockitoBean private RegisterPaymentUseCase registerPaymentUseCase;
  @MockitoBean private GetPaymentProofUseCase getPaymentProofUseCase;

  private WebTestClient client;

  @BeforeEach
  void setUp() {
    client = WebTestClient.bindToApplicationContext(context).build();
  }

  private String bearer(Role role) {
    var now = Instant.now();
    var claims =
        JwtClaimsSet.builder()
            .issuer("house-bills-be")
            .subject("user-id")
            .issuedAt(now)
            .expiresAt(now.plus(15, ChronoUnit.MINUTES))
            .claim("role", role.name())
            .build();
    return "Bearer "
        + jwtEncoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
  }

  private static TenantBillMonthly paidBill(String proofFileId) {
    var tenant =
        Tenant.createTenant(
            new Id("property-1"), new Id("user-id"), true, LocalDate.of(2026, 1, 1), null,
            "12345678", TypeIdentifierDocument.PASSPORT);
    var bill =
        TenantBillMonthly.create(
            new Id("bm-1"), tenant.getId(), null, null, null, null, null, null, List.of());
    bill.markAsPaid(PAID_AT, proofFileId);
    return bill;
  }

  private static MultipartBodyBuilder withFile(String fileName, byte[] content) {
    var builder = new MultipartBodyBuilder();
    builder.part("file", content).filename(fileName).contentType(MediaType.APPLICATION_PDF);
    return builder;
  }

  @Test
  void aTenantMarksTheMonthPaidWithAProof() {
    // given
    var bill = paidBill("file-1");
    when(registerPaymentUseCase.execute(any())).thenReturn(Mono.just(bill));

    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .body(BodyInserters.fromMultipartData(withFile("receipt.pdf", PDF).build()))
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.tenantBillMonthlyId").isEqualTo(bill.getId().value())
        .jsonPath("$.paid").isEqualTo(true)
        .jsonPath("$.paidAt").isEqualTo("2027-01-05T10:00:00Z")
        .jsonPath("$.hasProof").isEqualTo(true);
    var command = ArgumentCaptor.forClass(RegisterPaymentCommand.class);
    verify(registerPaymentUseCase).execute(command.capture());
    assertEquals(new Id("tbm-1"), command.getValue().tenantBillMonthlyId());
    assertEquals("application/pdf", command.getValue().proof().orElseThrow().contentType());
    assertEquals("receipt.pdf", command.getValue().proof().orElseThrow().fileName());
  }

  @Test
  void aTenantMarksTheMonthPaidWithoutAProof() {
    // given
    when(registerPaymentUseCase.execute(any())).thenReturn(Mono.just(paidBill(null)));

    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.paid").isEqualTo(true)
        .jsonPath("$.hasProof").isEqualTo(false);
    var command = ArgumentCaptor.forClass(RegisterPaymentCommand.class);
    verify(registerPaymentUseCase).execute(command.capture());
    assertTrue(command.getValue().proof().isEmpty());
  }

  @Test
  void aMultipartWithoutAFilePartIsAPaymentWithoutAProof() {
    // given
    when(registerPaymentUseCase.execute(any())).thenReturn(Mono.just(paidBill(null)));
    var builder = new MultipartBodyBuilder();
    builder.part("note", "paid by transfer");

    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .body(BodyInserters.fromMultipartData(builder.build()))
        .exchange()
        .expectStatus().isOk();
    var command = ArgumentCaptor.forClass(RegisterPaymentCommand.class);
    verify(registerPaymentUseCase).execute(command.capture());
    assertTrue(command.getValue().proof().isEmpty());
  }

  @Test
  void anUnsupportedFileIsRejectedWithoutCallingTheUseCase() {
    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .body(BodyInserters.fromMultipartData(withFile("receipt.pdf", "just text".getBytes()).build()))
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("The payment proof must be a PDF, PNG or JPEG file");
    verifyNoInteractions(registerPaymentUseCase);
  }

  @Test
  void anEmptyFileIsRejectedWithoutCallingTheUseCase() {
    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .body(BodyInserters.fromMultipartData(withFile("receipt.pdf", new byte[0]).build()))
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("The payment proof file is empty");
    verifyNoInteractions(registerPaymentUseCase);
  }

  @Test
  void aFileOverTenMegabytesIsRejectedWithoutCallingTheUseCase() {
    // given
    byte[] big = new byte[PaymentProof.MAX_SIZE_BYTES + 1];
    System.arraycopy(PDF, 0, big, 0, PDF.length);

    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .body(BodyInserters.fromMultipartData(withFile("big.pdf", big).build()))
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.detail").isEqualTo("The payment proof file is larger than 10 MB");
    verifyNoInteractions(registerPaymentUseCase);
  }

  @Test
  void anAdminCannotMarkATenantMonthPaid() {
    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange()
        .expectStatus().isForbidden();
    verifyNoInteractions(registerPaymentUseCase);
  }

  @Test
  void markingPaidRequiresAuthentication() {
    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment").exchange().expectStatus().isUnauthorized();
    verifyNoInteractions(registerPaymentUseCase);
  }

  @Test
  void anotherTenantsBillIsNotFound() {
    // given
    when(registerPaymentUseCase.execute(any())).thenReturn(Mono.error(new TenantBillNotFoundException()));

    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .exchange()
        .expectStatus().isNotFound()
        .expectBody().jsonPath("$.detail").isEqualTo("Tenant bill not found");
  }

  @Test
  void theProofIsReturnedInlineWithItsType() {
    // given
    when(getPaymentProofUseCase.execute(new Id("tbm-1")))
        .thenReturn(Mono.just(new StoredFile("receipt.pdf", "application/pdf", PDF)));

    // when / then
    client.get().uri("/api/v1/tenant-bills/tbm-1/payment-proof")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN))
        .exchange()
        .expectStatus().isOk()
        .expectHeader().contentType(MediaType.APPLICATION_PDF)
        .expectHeader().valueEquals(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"receipt.pdf\"; filename*=UTF-8''receipt.pdf")
        .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
        .expectBody(byte[].class).isEqualTo(PDF);
  }

  @Test
  void aMissingProofIsNotFound() {
    // given
    when(getPaymentProofUseCase.execute(new Id("tbm-1")))
        .thenReturn(Mono.error(new PaymentProofNotFoundException()));

    // when / then
    client.get().uri("/api/v1/tenant-bills/tbm-1/payment-proof")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .exchange()
        .expectStatus().isNotFound()
        .expectBody().jsonPath("$.detail").isEqualTo("Payment proof not found");
  }

  @Test
  void readingAProofRequiresAuthentication() {
    // when / then
    client.get().uri("/api/v1/tenant-bills/tbm-1/payment-proof").exchange().expectStatus().isUnauthorized();
    verifyNoInteractions(getPaymentProofUseCase);
  }

  @Test
  void aPartOverTheMultipartLimitIsRejectedWithoutCallingTheUseCase() {
    // given
    byte[] huge = new byte[12 * 1024 * 1024];
    System.arraycopy(PDF, 0, huge, 0, PDF.length);

    // when / then
    client.post().uri("/api/v1/me/bills/tbm-1/payment")
        .header(HttpHeaders.AUTHORIZATION, bearer(Role.TENANT))
        .body(BodyInserters.fromMultipartData(withFile("huge.pdf", huge).build()))
        .exchange()
        .expectStatus().isBadRequest();
    verifyNoInteractions(registerPaymentUseCase);
  }
}
