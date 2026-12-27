package pe.com.peruapps.house_bills_be.application.service;

import static org.mockito.Mockito.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.*;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class DeletedPropertyRegressionTest {
  Id admin = new Id("admin");
  Id other = new Id("other");

  Property deleted() {
    return Property.reconstitute(new Id("p"), "n", "a", null, admin, null, true, Instant.now(), admin);
  }

  @Test
  void billTemplatesOfDeletedPropertyAre404() {
    PropertyPort pp = mock(PropertyPort.class);
    when(pp.findById(new Id("p"))).thenReturn(Mono.just(deleted()));
    CurrentUserPort cu = mock(CurrentUserPort.class);
    User u = mock(User.class);
    when(u.getId()).thenReturn(admin);
    when(cu.getFromContext()).thenReturn(Mono.just(u));
    var uc = new ListBillsUseCaseImpl(cu, new AdministeredPropertyFinder(pp), mock(BillPort.class));
    StepVerifier.create(uc.execute(new Id("p"), false)).expectError(PropertyNotFoundException.class).verify();
  }

  @Test
  void otherAdminCannotReadDeleted() {
    PropertyPort pp = mock(PropertyPort.class);
    when(pp.findById(new Id("p"))).thenReturn(Mono.just(deleted()));
    var f = new AdministeredPropertyFinder(pp);
    StepVerifier.create(f.findReadable(new Id("p"), other)).expectError(PropertyNotFoundException.class).verify();
  }

  @Test
  void legacyDocumentWithoutDeletionFieldsIsOpenForBilling() {
    var p = Property.reconstitute(new Id("p"), "n", "a", null, admin, null, true, null, null);
    org.junit.jupiter.api.Assertions.assertTrue(p.isOpenForBilling());
    org.junit.jupiter.api.Assertions.assertFalse(p.isDeleted());
  }
}
