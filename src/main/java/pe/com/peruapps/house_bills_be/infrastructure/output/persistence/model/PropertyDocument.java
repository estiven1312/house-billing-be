package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** {@code deletedAt} and {@code deletedBy} are absent until the property is soft-deleted. */
@Document(collection = "properties")
public record PropertyDocument(
    @Id String id,
    String name,
    String address,
    String description,
    Boolean active,
    String adminId,
    String photoId,
    Instant deletedAt,
    String deletedBy) {}
