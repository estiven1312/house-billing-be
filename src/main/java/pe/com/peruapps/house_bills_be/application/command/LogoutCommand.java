package pe.com.peruapps.house_bills_be.application.command;

public record LogoutCommand(String refreshToken) {
  @Override
  public String toString() {
    return "LogoutCommand[refreshToken=****]";
  }
}
