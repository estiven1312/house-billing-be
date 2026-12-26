package pe.com.peruapps.house_bills_be.domain.vo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPaymentProofException;

class PaymentProofTest {

  private static byte[] startingWith(int... header) {
    byte[] content = new byte[16];
    for (int index = 0; index < header.length; index++) {
      content[index] = (byte) header[index];
    }
    return content;
  }

  @Test
  void aPdfIsDetectedFromItsBytes() {
    // given
    byte[] pdf = startingWith('%', 'P', 'D', 'F', '-');

    // when
    var proof = PaymentProof.of("receipt.png", pdf);

    // then
    assertEquals("application/pdf", proof.contentType());
  }

  @ParameterizedTest
  @CsvSource({"137,80,78,71,image/png", "255,216,255,0,image/jpeg"})
  void imagesAreDetectedFromTheirBytes(int b0, int b1, int b2, int b3, String expected) {
    // given
    byte[] image = startingWith(b0, b1, b2, b3);

    // when
    var proof = PaymentProof.of("proof", image);

    // then
    assertEquals(expected, proof.contentType());
  }

  @Test
  void anUnsupportedTypeIsRejectedEvenWithAnAllowedName() {
    // given
    byte[] text = "hello, this is not a picture".getBytes();

    // when / then
    assertThrows(InvalidPaymentProofException.class, () -> PaymentProof.of("proof.pdf", text));
  }

  @Test
  void aFileOverTenMegabytesIsRejected() {
    // given
    byte[] big = new byte[PaymentProof.MAX_SIZE_BYTES + 1];
    System.arraycopy(startingWith('%', 'P', 'D', 'F'), 0, big, 0, 4);

    // when / then
    assertThrows(InvalidPaymentProofException.class, () -> PaymentProof.of("big.pdf", big));
  }

  @Test
  void anEmptyFileIsRejected() {
    // when / then
    assertThrows(InvalidPaymentProofException.class, () -> PaymentProof.of("empty.pdf", new byte[0]));
  }

  @Test
  void theContentIsCopiedSoLaterChangesDoNotAffectIt() {
    // given
    byte[] pdf = startingWith('%', 'P', 'D', 'F');
    var proof = PaymentProof.of("receipt.pdf", pdf);

    // when
    Arrays.fill(pdf, (byte) 0);

    // then
    assertEquals('%', proof.content()[0]);
  }
}
