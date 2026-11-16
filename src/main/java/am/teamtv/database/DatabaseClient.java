package am.teamtv.database;

import am.teamtv.config.TestConfig;
import com.fasterxml.jackson.databind.JsonNode;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DatabaseClient {

    public Connection getConnection(String alias)
            throws SQLException {

        JsonNode db = TestConfig.database(alias);

        String host = requiredText(db, "host");
        int port = db.path("port").asInt();
        String name = requiredText(db, "name");

        String credentialsKey =
                requiredText(db, "credentialsKey");

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(
                    "Invalid database port for " + alias
            );
        }

        String url = "jdbc:mysql://"
                + host + ":"
                + port + "/"
                + name;

        Connection connection = DriverManager.getConnection(
                url,
                TestConfig.dbUsername(credentialsKey),
                TestConfig.dbPassword(credentialsKey)
        );

        connection.setReadOnly(true);

        return connection;
    }

    private String requiredText(
            JsonNode node,
            String key
    ) {
        JsonNode value = node.path(key);

        if (!value.isTextual()
                || value.asText().isBlank()) {
            throw new IllegalArgumentException(
                    "Missing database configuration: " + key
            );
        }

        return value.asText();
    }

    public <T> T queryOne(
            String alias,
            String sql,
            RowMapper<T> mapper,
            Object... parameters
    ) throws SQLException {

        try (
                Connection connection = getConnection(alias);
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setQueryTimeout(30);

            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }

            try (ResultSet rs = statement.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Query returned no rows"
                    );
                }

                return mapper.map(rs);
            }
        }
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }
}
