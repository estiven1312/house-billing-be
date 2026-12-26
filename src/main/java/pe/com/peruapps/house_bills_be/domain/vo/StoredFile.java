package pe.com.peruapps.house_bills_be.domain.vo;

import java.util.Arrays;
import java.util.Objects;

/** A file as it is stored and read back: its name, content type and bytes. */
public record StoredFile(String fileName, String contentType, byte[] content) {

  public StoredFile {
    Objects.requireNonNull(fileName, "fileName must not be null");
    Objects.requireNonNull(contentType, "contentType must not be null");
    content = Objects.requireNonNull(content, "content must not be null").clone();
  }

  @Override
  public byte[] content() {
    return content.clone();
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof StoredFile file
        && fileName.equals(file.fileName)
        && contentType.equals(file.contentType)
        && Arrays.equals(content, file.content);
  }

  @Override
  public int hashCode() {
    return Objects.hash(fileName, contentType, Arrays.hashCode(content));
  }

  @Override
  public String toString() {
    return "StoredFile[fileName=" + fileName + ", contentType=" + contentType + ", size=" + content.length + "]";
  }
}
