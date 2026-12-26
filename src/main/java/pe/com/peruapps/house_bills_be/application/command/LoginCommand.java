package pe.com.peruapps.house_bills_be.application.command;

/** {@code username} is matched in lowercase (backlog feature 24). */
public record LoginCommand(String username, String password) {
  @Override
  public String toString() {
    return "LoginCommand[username=" + username + ", password=****]";
  }
}
