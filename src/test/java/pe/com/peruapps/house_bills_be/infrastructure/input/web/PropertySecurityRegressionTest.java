package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class PropertySecurityRegressionTest {
  @Autowired ApplicationContext context;
  @Autowired JwtEncoder jwtEncoder;

  String tenant() {
    var now = Instant.now();
    var c = JwtClaimsSet.builder().issuer("house-bills-be").subject("t").issuedAt(now)
        .expiresAt(now.plus(15, ChronoUnit.MINUTES)).claim("role", "TENANT").build();
    return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), c)).getTokenValue();
  }

  @Test
  void tenantGets403OnEveryPropertyOperation() {
    var client = WebTestClient.bindToApplicationContext(context).build();
    String[][] ops = {{"POST", "/api/v1/properties"}, {"GET", "/api/v1/properties"}, {"GET", "/api/v1/properties/x"},
        {"PUT", "/api/v1/properties/x"}, {"DELETE", "/api/v1/properties/x"}, {"POST", "/api/v1/properties/x/deactivation"},
        {"GET", "/api/v1/properties/x/bills"}};
    for (String[] op : ops) {
      client.method(org.springframework.http.HttpMethod.valueOf(op[0])).uri(op[1])
          .header(HttpHeaders.AUTHORIZATION, tenant()).contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
          .exchange().expectStatus().isForbidden();
    }
  }
}
