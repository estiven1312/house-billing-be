package pe.com.peruapps.house_bills_be.domain.port;

import java.time.Instant;
import pe.com.peruapps.house_bills_be.domain.vo.FileOrigin;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;

/**
 * Stores uploaded files (payment proofs, later invoices, contracts, meter photos). Callers check
 * who may store or read a file. Stored bytes are never erased by this port.
 */
public interface FileStoragePort {

  /** Stores the file and returns its id. */
  Mono<String> store(StoredFile file, FileOrigin origin);

  /** The stored file, also when it is marked deleted, or empty when no file has that id. */
  Mono<StoredFile> read(String fileId);

  /**
   * Soft delete: records who replaced or removed the file and when; the file stays readable. A
   * file stored before metadata was recorded is left as it is.
   */
  Mono<Void> markDeleted(String fileId, Id by, Instant at);
}
