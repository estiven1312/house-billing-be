package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.UserDocument;

@Component
public class UserDocumentMapper {

  public UserDocument toDocument(User user) {
    return new UserDocument(
        user.getId().value(),
        user.getName(),
        user.getLastName(),
        user.getEmail().value(),
        user.getUserName(),
        user.getPhoneNumber().value(),
        user.getPasswordHash(),
        user.getRole().name(),
        user.getStatus().name());
  }

  public User toDomain(UserDocument document) {
    return User.reconstituteUser(
        new Id(document.id()),
        document.name(),
        document.lastName(),
        new Email(document.email()),
        document.userName(),
        new PhoneNumber(document.phoneNumber()),
        document.passwordHash(),
        Role.valueOf(document.role()),
        UserStatus.valueOf(document.status()));
  }
}
