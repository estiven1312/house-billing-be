package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class PropertyDocumentMapperTest {

  private final PropertyDocumentMapper mapper = new PropertyDocumentMapper();

  @Test
  void shouldKeepEveryFieldInARoundTrip() {
    // given
    var property = Property.create("Tower", "Main St 1", "desc", new Id("admin-1"), "photo-1");
    property.deactivate();
    property.delete(new Id("admin-1"), java.time.Instant.parse("2026-12-26T10:00:00Z"));

    // when
    var restored = mapper.toDomain(mapper.toDocument(property));

    // then
    assertAll(
        () -> assertEquals(property.getId(), restored.getId()),
        () -> assertEquals(property.getName(), restored.getName()),
        () -> assertEquals(property.getAddress(), restored.getAddress()),
        () -> assertEquals(property.getDescription(), restored.getDescription()),
        () -> assertEquals(property.getAdminId(), restored.getAdminId()),
        () -> assertEquals(property.getPhotoId(), restored.getPhotoId()),
        () -> assertEquals(property.getDeletedAt(), restored.getDeletedAt()),
        () -> assertEquals(property.getDeletedBy(), restored.getDeletedBy()),
        () -> assertEquals(Boolean.FALSE, restored.getActive()));
  }
}
