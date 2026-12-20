package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Getter
@Setter
@Document(collection = "properties")
public class PropertyEntity {
  @Id private String id;

  @Field("name")
  private String name;

  @Field("address")
  private String address;

  @Field("description")
  private String description;

  private Boolean active;
  private String adminId;
  private String photoId;
}
