package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.RefreshToken;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

public interface RefreshTokenPort {
  Mono<RefreshToken> save(RefreshToken refreshToken);

  Mono<RefreshToken> findByTokenDigest(String tokenDigest);

  Mono<Void> revokeAllByUserId(Id userId);
}
