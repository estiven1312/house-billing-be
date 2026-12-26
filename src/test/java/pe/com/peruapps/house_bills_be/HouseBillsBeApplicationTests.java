package pe.com.peruapps.house_bills_be;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-with-at-least-32-bytes!!")
class HouseBillsBeApplicationTests {

    @Test
    void contextLoads() {
    }

}
