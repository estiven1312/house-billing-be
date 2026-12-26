package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * Finds a property the given user administers. A missing property and another admin's property
 * give the same {@link PropertyNotFoundException}, so ids cannot be probed.
 */
@Component
@RequiredArgsConstructor
public class AdministeredPropertyFinder {

  private final PropertyPort propertyPort;

  public Mono<Property> find(Id propertyId, Id userId) {
    return propertyPort
        .findById(propertyId)
        .filter(property -> userId.equals(property.getAdminId()))
        .switchIfEmpty(Mono.error(PropertyNotFoundException::new));
  }
}
