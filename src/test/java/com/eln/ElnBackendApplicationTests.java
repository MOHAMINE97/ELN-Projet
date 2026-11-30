package com.eln;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;

@SpringBootTest
class ElnBackendApplicationTests extends AbstractIntegrationTest {

	@Test
	void contextLoads() {
		// Si ce test passe, Spring + PostgreSQL (Testcontainers) démarrent correctement
	}

}
