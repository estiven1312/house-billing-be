package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
public class TeenantBillMonthly {
  private Id billMonthlyId;
  private Id tenantId;
  private BigDecimal lastMonthMeasure;
  private BigDecimal currentMonthMeasure;
  private String paymentBillFileId;
  private BigDecimal calculatedFee;
  private BigDecimal deficitsOrSurpluses;
  private BigDecimal finalTotalFee;
  private List<TeenantBillMonthlyItem> feeItems;

}
