package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.TenantAlreadyRegisteredException;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveTenantRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class TenantPersistenceAdapter implements TenantPort {

  private final ReactiveTenantRepository repository;
  private final TenantDocumentMapper mapper;

  @Override
  public Flux<Tenant> findByPropertyId(Id propertyId) {
    return repository.findByPropertyId(propertyId.value()).map(mapper::toDomain);
  }

  @Override
  public Mono<Tenant> findById(Id tenantId) {
    return repository.findById(tenantId.value()).map(mapper::toDomain);
  }

  @Override
  public Flux<Tenant> findByUserId(Id userId) {
    return repository.findByUserId(userId.value()).map(mapper::toDomain);
  }

  /** The unique partial index on the active document turns a concurrent duplicate into an error. */
  @Override
  public Mono<Tenant> save(Tenant tenant) {
    return repository
        .save(mapper.toDocument(tenant))
        .map(mapper::toDomain)
        .onErrorMap(DuplicateKeyException.class, _ -> new TenantAlreadyRegisteredException());
  }

  @Override
  public Flux<Tenant> findActiveByPropertyIdAndDocument(
      Id propertyId, TypeIdentifierDocument documentType, String documentNumber) {
    return repository
        .findByPropertyIdAndActiveAndIdentifierDocumentTypeAndIdentifierDocumentNumber(
            propertyId.value(), true, documentType.name(), documentNumber)
        .map(mapper::toDomain);
  }
}
