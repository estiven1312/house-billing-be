package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/** Resolves the logged-in user from the access token subject (the user id). */
@Component
@RequiredArgsConstructor
public class CurrentUserSecurityAdapter implements CurrentUserPort {

  private final UserPort userPort;

  @Override
  public Mono<User> getFromContext() {
    return ReactiveSecurityContextHolder.getContext()
        .map(SecurityContext::getAuthentication)
        .filter(Authentication::isAuthenticated)
        .map(authentication -> new Id(authentication.getName()))
        .flatMap(userPort::findById)
        .switchIfEmpty(
            Mono.error(() -> new AuthenticationCredentialsNotFoundException("No authenticated user")));
  }
}
