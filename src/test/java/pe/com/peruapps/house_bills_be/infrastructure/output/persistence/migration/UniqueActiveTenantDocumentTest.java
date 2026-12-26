package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mongodb.MongoClientSettings;
import org.bson.BsonDocument;
import org.bson.codecs.configuration.CodecRegistries;
import org.junit.jupiter.api.Test;

class UniqueActiveTenantDocumentTest {

  private final _0005__UniqueActiveTenantDocument change = new _0005__UniqueActiveTenantDocument();

  @Test
  void theIndexIsUniquePerPropertyAndDocumentAndOnlyForActiveTenants() {
    // when
    var keys = change.indexKeys().toBsonDocument(BsonDocument.class, CodecRegistries.fromRegistries(MongoClientSettings.getDefaultCodecRegistry()));
    var options = change.indexOptions();

    // then
    assertEquals("{\"propertyId\": 1, \"identifierDocumentType\": 1, \"identifierDocumentNumber\": 1}", keys.toJson());
    assertTrue(options.isUnique());
    assertEquals(
        "{\"active\": true}",
        options.getPartialFilterExpression().toBsonDocument(BsonDocument.class, MongoClientSettings.getDefaultCodecRegistry()).toJson());
  }
}
