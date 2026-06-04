package pe.com.peruapps.house_bills_be.domain.vo;

import io.netty.util.internal.StringUtil;

import java.util.UUID;

public record Id(String value) {
  public Id {
    if (StringUtil.isNullOrEmpty(value))
      throw new IllegalArgumentException("Id cannot null or Empty");
  }

  public static Id generate() {
    return new Id(UUID.randomUUID().toString());
  }
}
