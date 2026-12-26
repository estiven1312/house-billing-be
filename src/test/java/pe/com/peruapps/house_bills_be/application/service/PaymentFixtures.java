package pe.com.peruapps.house_bills_be.application.service;

import java.time.LocalDate;
import java.util.List;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PaymentProof;

final class PaymentFixtures {

  static final Id PROPERTY_ID = new Id("property-1");

  private PaymentFixtures() {}

  static Tenant tenantOf(Id userId) {
    return Tenant.createTenant(
        PROPERTY_ID, userId, true, LocalDate.of(2026, 1, 1), null, "12345678", TypeIdentifierDocument.PASSPORT);
  }

  static TenantBillMonthly billOf(Tenant tenant) {
    return TenantBillMonthly.create(
        new Id("bm-1"), tenant.getId(), null, null, null, null, null, null, List.of());
  }

  static Property propertyAdministeredBy(Id adminId) {
    return Property.reconstitute(PROPERTY_ID, "Tower", "Street 1", null, adminId, null, true, null, null);
  }

  static PaymentProof pdfProof() {
    return PaymentProof.of("receipt.pdf", new byte[] {'%', 'P', 'D', 'F', '-', '1'});
  }
}
