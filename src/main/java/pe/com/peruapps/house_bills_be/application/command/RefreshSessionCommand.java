package pe.com.peruapps.house_bills_be.application.command;

public record RefreshSessionCommand(String refreshToken) {
  @Override
  public String toString() {
    return "RefreshSessionCommand[refreshToken=****]";
  }
}
