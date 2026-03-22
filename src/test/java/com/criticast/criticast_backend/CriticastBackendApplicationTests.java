package com.criticast.criticast_backend;

import org.junit.jupiter.api.Test;

/** Context-load smoke test — uses the shared Testcontainers PostgreSQL from AbstractIntegrationTest. */
class CriticastBackendApplicationTests extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
        // Passes if the Spring context starts successfully against the test DB
    }
}
