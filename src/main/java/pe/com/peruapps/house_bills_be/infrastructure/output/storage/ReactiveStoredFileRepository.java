package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

public interface ReactiveStoredFileRepository
    extends ReactiveMongoRepository<StoredFileDocument, String> {}
