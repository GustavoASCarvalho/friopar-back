package com.friopar.back;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
	"mercadolivre.client-id=test-client-id",
	"mercadolivre.client-secret=test-client-secret"
})
class FrioparBackApplicationTests {

	@Test
	void contextLoads() {
	}

}
