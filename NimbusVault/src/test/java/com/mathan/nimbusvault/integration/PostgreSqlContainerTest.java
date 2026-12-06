
package com.mathan.nimbusvault.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class PostgreSqlContainerTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("nimbusvault_test")
                    .withUsername("test")
                    .withPassword("test");

    @Test
    void shouldConnectToPostgreSQLContainer() throws Exception {

        try (Connection connection = DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword());

             Statement statement = connection.createStatement();

             ResultSet resultSet = statement.executeQuery("SELECT 1")) {

            assertTrue(connection.isValid(2));

            assertTrue(resultSet.next());

            assertEquals(1, resultSet.getInt(1));
        }
    }
}
