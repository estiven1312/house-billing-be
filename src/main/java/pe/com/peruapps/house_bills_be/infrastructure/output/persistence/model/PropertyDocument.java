package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "properties")
public record PropertyDocument(
    @Id String id,
    String name,
    String address,
    String description,
    Boolean active,
    String adminId,
    String photoId) {}
