package com.workspace;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:context-tests")
class WorkspaceApplicationTests {

	@Test
	void contextLoads() {
	}

}
