package pe.com.peruapps.house_bills_be.domain.exception;

public class InvalidRefreshTokenException extends DomainException {

  public InvalidRefreshTokenException() {
    super("Refresh token is invalid, expired or revoked");
  }
}
