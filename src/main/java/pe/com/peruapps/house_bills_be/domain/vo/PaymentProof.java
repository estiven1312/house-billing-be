package pe.com.peruapps.house_bills_be.domain.vo;

import java.util.Arrays;
import java.util.Objects;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPaymentProofException;

/**
 * A payment proof file: a PDF, PNG or JPEG of at most 10 MB. The type is detected from the file's
 * first bytes, never from its name, so a renamed file cannot pass as another type.
 */
public record PaymentProof(String fileName, String contentType, byte[] content) {

  public static final int MAX_SIZE_BYTES = 10 * 1024 * 1024;

  private static final byte[] PDF = {'%', 'P', 'D', 'F'};
  private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G'};
  private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

  public PaymentProof {
    Objects.requireNonNull(contentType, "contentType must not be null");
    content = Objects.requireNonNull(content, "content must not be null").clone();
    fileName = fileName == null || fileName.isBlank() ? "payment-proof" : fileName;
  }

  public static PaymentProof of(String fileName, byte[] content) {
    if (content == null || content.length == 0) {
      throw new InvalidPaymentProofException("The payment proof file is empty");
    }
    if (content.length > MAX_SIZE_BYTES) {
      throw new InvalidPaymentProofException("The payment proof file is larger than 10 MB");
    }
    return new PaymentProof(fileName, detectContentType(content), content);
  }

  private static String detectContentType(byte[] content) {
    if (startsWith(content, PDF)) return "application/pdf";
    if (startsWith(content, PNG)) return "image/png";
    if (startsWith(content, JPEG)) return "image/jpeg";
    throw new InvalidPaymentProofException("The payment proof must be a PDF, PNG or JPEG file");
  }

  private static boolean startsWith(byte[] content, byte[] header) {
    return content.length >= header.length
        && Arrays.equals(content, 0, header.length, header, 0, header.length);
  }

  @Override
  public byte[] content() {
    return content.clone();
  }

  public StoredFile toStoredFile() {
    return new StoredFile(fileName, contentType, content);
  }

  public int size() {
    return content.length;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof PaymentProof proof
        && fileName.equals(proof.fileName)
        && contentType.equals(proof.contentType)
        && Arrays.equals(content, proof.content);
  }

  @Override
  public int hashCode() {
    return Objects.hash(fileName, contentType, Arrays.hashCode(content));
  }

  @Override
  public String toString() {
    return "PaymentProof[fileName=" + fileName + ", contentType=" + contentType + ", size=" + content.length + "]";
  }
}
