package com.codeinsight.integration;

import com.codeinsight.util.AppConfig;
import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PostgreSQLConnectivityTest {
    @Test
    void verifiesConfiguredPostgreSQLDatasource() throws Exception {
        String url = AppConfig.get("POSTGRESQL_JDBC_URL");
        String user = AppConfig.get("POSTGRESQL_USER");
        String password = AppConfig.get("POSTGRESQL_PASSWORD");
        assumeTrue(url != null && user != null && password != null,
                "POSTGRESQL_JDBC_URL, POSTGRESQL_USER and POSTGRESQL_PASSWORD must be configured");

        try (Connection connection = DriverManager.getConnection(url, user, password);
             ResultSet result = connection.createStatement().executeQuery("SELECT 1")) {
            result.next();
            assertEquals(1, result.getInt(1));
        }

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT to_regclass('public.analyses')");
             ResultSet result = statement.executeQuery()) {
            result.next();
            assertNotNull(result.getString(1), "WildFly should create the PostgreSQL analyses table");
        }
    }
}
