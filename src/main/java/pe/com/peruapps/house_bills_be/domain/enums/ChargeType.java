package pe.com.peruapps.house_bills_be.domain.enums;

import pe.com.peruapps.house_bills_be.domain.entity.BillMonthlyItem;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * ChargeType indicates how the proportion of calculus is applied
 * <li>GENERAL: The quantity of the item Bill for each tenant is divided between number of teenants
 * <li>PER_CONSUME: The feeAmount of the item Bill depends on feeAmount * teenant consumption
 * <li>PROPORTIONAL: The feeAmount of the item Bill is proportional to the consumption of the
 *     tenant, but the total feeAmount of the item Bill is fixed, so the feeAmount of each tenant is
 *     calculated as (tenant consumption / total consumption) * feeAmount
 * <li>PER_TEENANT: The feeAmount of the item Bill is equal to every teenant
 */
public enum ChargeType {
  GENERAL,
  PER_CONSUME,
  PROPORTIONAL,
  PER_TEENANT;

  private static final int SCALE = 2;
  /**
   * Calculates the amount to charge for a bill item according to the current charge type.
   *
   * <p>The calculation uses the bill item configuration together with the total bill consumption,
   * the tenant's own consumption, and the number of tenants involved in the split.
   *
   * <p>Behavior by type:
   *
   * <ul>
   *   <li><b>GENERAL</b>: splits the configured fee equally among all tenants.
   *   <li><b>PER_CONSUME</b>: multiplies the configured fee by the tenant consumption.
   *   <li><b>PROPORTIONAL</b>: distributes the tenant consumption proportionally against the total
   *       consumption; if the total consumption is zero, returns zero to avoid division by zero.
   *   <li><b>PER_TEENANT</b>: returns the configured fee without modification.
   * </ul>
   *
   * @param item bill item configuration, including the fee amount and charge type
   * @param totalConsumption total consumption for the bill
   * @param tenantConsumption consumption attributable to the tenant
   * @param numberOfTenants number of tenants sharing the charge
   * @return the calculated charge amount rounded according to the underlying charge type logic
   * @see BillMonthlyItem
   */
  public BigDecimal calculateCharge(
      BillMonthlyItem item,
      BigDecimal totalConsumption,
      BigDecimal tenantConsumption,
      int numberOfTenants) {
    return switch (this) {
      case GENERAL ->
          item.getFeeAmount().divide(BigDecimal.valueOf(numberOfTenants), SCALE, RoundingMode.CEILING);
      case PER_CONSUME -> item.getFeeAmount().multiply(tenantConsumption);
      case PROPORTIONAL -> {
        if (totalConsumption.compareTo(BigDecimal.ZERO) == 0) {
          yield BigDecimal.ZERO;
        }
        yield item.getFeeAmount()
            .multiply(tenantConsumption)
            .divide(totalConsumption, SCALE, RoundingMode.CEILING);
      }
      case PER_TEENANT -> item.getFeeAmount();
    };
  }
}
