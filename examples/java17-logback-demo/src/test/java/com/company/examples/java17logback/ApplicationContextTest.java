package com.company.examples.java17logback;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"company.logging.mode=local", "company.logging.access.enabled=false"})
class ApplicationContextTest {
    @Test
    void contextLoads() {
    }
}
