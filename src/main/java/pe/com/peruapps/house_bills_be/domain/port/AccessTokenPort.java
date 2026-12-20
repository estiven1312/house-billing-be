package pe.com.peruapps.house_bills_be.domain.port;

import java.time.Instant;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.vo.AccessToken;

/** Issues signed access tokens for authenticated users. */
public interface AccessTokenPort {
  AccessToken issue(User user, Instant issuedAt);
}
