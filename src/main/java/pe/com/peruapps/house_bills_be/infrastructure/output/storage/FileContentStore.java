package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;

/** Keeps the bytes of files. A new provider is one more implementation of this interface. */
public interface FileContentStore {

  FileStoreName name();

  /** Writes the bytes under a new key and returns it; existing content is never overwritten. */
  Mono<String> put(StoredFile file);

  /** The bytes under that key, or empty when there are none. */
  Mono<byte[]> get(String key);
}
