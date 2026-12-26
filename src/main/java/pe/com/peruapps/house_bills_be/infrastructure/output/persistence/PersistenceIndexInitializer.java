package pe.com.peruapps.house_bills_be.infrastructure.output.persistence;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.UserDocument;

/** Creates the indexes the persistence adapters rely on (e.g. unique user email). */
@Slf4j
@Component
@RequiredArgsConstructor
public class PersistenceIndexInitializer {

  private final ReactiveMongoTemplate mongoTemplate;

  @EventListener(ApplicationReadyEvent.class)
  public void createIndexes() {
    mongoTemplate
        .indexOps(UserDocument.class)
        .createIndex(new Index("email", Sort.Direction.ASC).unique())
        .subscribe(
            index -> log.info("Index ready: users.{}", index),
            error -> log.error("Could not create users indexes", error));
  }
}
