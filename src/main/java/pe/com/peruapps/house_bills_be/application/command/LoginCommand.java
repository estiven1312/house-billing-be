package pe.com.peruapps.house_bills_be.application.command;

public record LoginCommand(String email, String password) {
  @Override
  public String toString() {
    return "LoginCommand[email=" + email + ", password=****]";
  }
}
