package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.User;
import reactor.core.publisher.Mono;

public interface CurrentUserPort {
    Mono<User> getFromContext();
}
