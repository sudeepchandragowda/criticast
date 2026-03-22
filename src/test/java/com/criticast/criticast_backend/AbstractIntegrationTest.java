package com.criticast.criticast_backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

/**
 * Base class for integration tests.
 *
 * The PostgreSQL container is started once for the entire test run via a static
 * initializer (singleton container pattern). This prevents the container from
 * being stopped and restarted between test classes, which would cause connection
 * failures because Spring caches the application context (and the DataSource URL
 * it was configured with) across test classes.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
public abstract class AbstractIntegrationTest {

    // Singleton — started once, shared across all test classes in the same JVM run.
    // Testcontainers registers a JVM shutdown hook to stop it automatically.
    static final PostgreSQLContainer<?> POSTGRES;

    static {
        POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("criticast_test")
                .withUsername("test")
                .withPassword("test");
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void registerDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("anthropic.api.key", () -> "");
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DataSource dataSource;

    protected MockMvc mockMvc;

    // Instantiated directly — ObjectMapper is not registered as a bean in the Spring Boot 4 MVC starter
    protected final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        // Wipe all rows before every test so each test starts from a clean slate
        try (Connection conn = dataSource.getConnection();
             Statement  stmt = conn.createStatement()) {
            stmt.execute(
                "TRUNCATE TABLE ai_insights, reviews, refresh_tokens, ideas, users " +
                "RESTART IDENTITY CASCADE"
            );
        }
    }
}
