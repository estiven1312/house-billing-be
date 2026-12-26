package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;

/** Stores uploaded files (payment proofs, later invoices, contracts, meter photos). */
public interface FileStoragePort {

  /** Stores the file and returns its id. Stored files are never erased by this port. */
  Mono<String> store(StoredFile file);

  /** The stored file, or empty when no file has that id. */
  Mono<StoredFile> read(String fileId);
}
