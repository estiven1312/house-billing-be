package pe.com.peruapps.house_bills_be.application.query;

import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.util.Objects;

public record FilterPropertyQuery(String searchText, Id adminId, Boolean isActive) {
  public FilterPropertyQuery {
    searchText = Objects.requireNonNullElse(searchText, "");
    Objects.requireNonNull(adminId, "adminId must not be null");
    isActive = Objects.requireNonNullElse(isActive, Boolean.TRUE);
  }
}
