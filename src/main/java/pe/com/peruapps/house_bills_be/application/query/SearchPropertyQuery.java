package pe.com.peruapps.house_bills_be.application.query;

import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.util.Objects;

public record SearchPropertyQuery(String searchText, Boolean isActive, boolean includeDeleted) {
  public SearchPropertyQuery {
    searchText = Objects.requireNonNullElse(searchText, "");
    isActive = Objects.requireNonNullElse(isActive, Boolean.TRUE);
  }
}
