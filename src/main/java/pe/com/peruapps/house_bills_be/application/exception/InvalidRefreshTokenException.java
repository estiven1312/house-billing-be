package pe.com.peruapps.house_bills_be.application.exception;

public class InvalidRefreshTokenException extends RuntimeException {

  public InvalidRefreshTokenException() {
    super("Refresh token is invalid, expired or revoked");
  }
}
