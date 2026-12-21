package com.aibusiness;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

@Component
public class DatabaseConnectionTest
        implements CommandLineRunner {

    private final DataSource dataSource;

    public DatabaseConnectionTest(DataSource dataSource) {

        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) throws Exception {

        System.out.println(
                "\n========================================"
        );

        System.out.println(
                "RENOFLOW DATABASE CONNECTION TEST"
        );

        System.out.println(
                "========================================"
        );

        String query = """
                SELECT
                    current_database() AS database_name,
                    current_user AS username,
                    version() AS database_version
                """;

        try (
                Connection connection =
                        dataSource.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(query)
        ) {

            if (!result.next()) {

                throw new IllegalStateException(
                        "Database returned no information."
                );
            }

            String databaseName =
                    result.getString("database_name");

            String username =
                    result.getString("username");

            if (!"renovateflow".equals(databaseName)
                    || !"renovateflow_user".equals(username)) {

                throw new IllegalStateException(
                        "Unexpected database or database user."
                );
            }

            System.out.println(
                    "Database: " + databaseName
            );

            System.out.println(
                    "Username: " + username
            );

            System.out.println(
                    "Version: "
                            + result.getString("database_version")
            );

            System.out.println(
                    "Connection status: SUCCESS"
            );

            System.out.println(
                    "========================================\n"
            );
        }
    }
}