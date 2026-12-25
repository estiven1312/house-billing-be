package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import reactor.test.StepVerifier;

class PasswordHasherSecurityAdapterTest {

  private final PasswordHasherSecurityAdapter passwordHasher =
      new PasswordHasherSecurityAdapter(new BCryptPasswordEncoder(4));

  @Test
  void shouldHashPasswordSoThatOnlyTheOriginalMatches() {
    // given
    var hash = passwordHasher.hash("secret-password").block();

    // when
    var originalMatches = passwordHasher.matches("secret-password", hash);
    var otherMatches = passwordHasher.matches("other-password", hash);

    // then
    assertNotEquals("secret-password", hash);
    StepVerifier.create(originalMatches).expectNext(true).verifyComplete();
    StepVerifier.create(otherMatches).expectNext(false).verifyComplete();
  }

  @Test
  void shouldCompareWithDecoyHashSoUnknownEmailsCostOneBcryptCheck() {
    // given
    var encoder = spy(new BCryptPasswordEncoder(4));
    var hasher = new PasswordHasherSecurityAdapter(encoder);

    // when
    var result = hasher.compareWithDecoy("secret-password");

    // then
    StepVerifier.create(result).verifyComplete();
    verify(encoder).matches(eq("secret-password"), startsWith("$2a$"));
  }
}
