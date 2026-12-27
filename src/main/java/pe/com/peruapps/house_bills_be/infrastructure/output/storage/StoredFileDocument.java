package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * What is known about an uploaded file. {@code store} and {@code contentKey} say where its bytes
 * are; {@code deletedAt} and {@code deletedBy} are absent until it is replaced or removed.
 */
@Document(collection = "stored_files")
public record StoredFileDocument(
    @Id String id,
    String fileName,
    String contentType,
    long size,
    String propertyId,
    String uploadedBy,
    Instant uploadedAt,
    FileStoreName store,
    String contentKey,
    Instant deletedAt,
    String deletedBy) {

  StoredFileDocument deleted(String by, Instant at) {
    return new StoredFileDocument(
        id, fileName, contentType, size, propertyId, uploadedBy, uploadedAt, store, contentKey, at, by);
  }
}
