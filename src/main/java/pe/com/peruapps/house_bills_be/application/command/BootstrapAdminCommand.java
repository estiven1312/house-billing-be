package pe.com.peruapps.house_bills_be.application.command;

public record BootstrapAdminCommand(
    String name, String lastName, String email, String userName, String phoneNumber,
    String password) {
  @Override
  public String toString() {
    return "BootstrapAdminCommand[email=" + email + ", password=****]";
  }
}
