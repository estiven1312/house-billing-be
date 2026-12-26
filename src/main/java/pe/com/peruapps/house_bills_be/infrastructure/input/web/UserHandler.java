package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.net.URI;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import pe.com.peruapps.house_bills_be.application.command.ChangeUserStatusCommand;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.use_case.ChangeUserStatusUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.CreateUserUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.ChangeUserStatusRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.CreateUserRequest;
import pe.com.peruapps.house_bills_be.infrastructure.input.web.dto.UserResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class UserHandler {

  private final RequestValidator requestValidator;
  private final CreateUserUseCase createUserUseCase;
  private final ChangeUserStatusUseCase changeUserStatusUseCase;

  public Mono<ServerResponse> create(ServerRequest request) {
    return requestValidator
        .body(request, CreateUserRequest.class)
        .map(
            body ->
                new CreateUserCommand(
                    body.name(),
                    body.lastName(),
                    body.email(),
                    Optional.empty(),
                    body.phoneNumber(),
                    body.password(),
                    body.role(),
                    Optional.empty()))
        .flatMap(createUserUseCase::execute)
        .flatMap(
            user ->
                ServerResponse.created(URI.create(UserRouter.USERS_PATH + "/" + user.getId().value()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(toResponse(user)));
  }

  public Mono<ServerResponse> changeStatus(ServerRequest request) {
    return Mono.fromCallable(() -> new Id(request.pathVariable("id")))
        .flatMap(
            userId ->
                requestValidator
                    .body(request, ChangeUserStatusRequest.class)
                    .map(body -> new ChangeUserStatusCommand(userId, body.status())))
        .flatMap(changeUserStatusUseCase::execute)
        .then(Mono.defer(() -> ServerResponse.noContent().build()));
  }

  private UserResponse toResponse(User user) {
    return new UserResponse(
        user.getId().value(),
        user.getName(),
        user.getLastName(),
        user.getEmail().value(),
        user.getUserName(),
        user.getPhoneNumber().value(),
        user.getRole(),
        user.getStatus());
  }
}
