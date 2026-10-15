package com.rumorsim.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens JDBC connections to the SQLite file {@code rumorsim.db} in the project folder
 * and creates the tables from {@code schema.sql}.
 */
public final class DBConnection {

    private static final String DB_FILE_NAME = "rumorsim.db";

    private static Path databasePath = Path.of(System.getProperty("user.dir")).resolve(DB_FILE_NAME);

    private DBConnection() {
    }

    /** Points the app at a different database file (used by tests). */
    public static void useDatabase(Path path) {
        databasePath = path;
    }

    /** Returns the database file currently in use. */
    public static Path databasePath() {
        return databasePath;
    }

    /** Opens a new connection. The caller closes it (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + databasePath.toAbsolutePath());
    }

    /** Runs every statement in schema.sql. Safe to call on every start (IF NOT EXISTS). */
    public static void initSchema() throws SQLException {
        String script = readSchemaScript();
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : script.split(";")) {
                if (!stripComments(sql).isBlank()) {
                    statement.execute(sql);
                }
            }
            // Databases created before the demo network existed have no "network" column yet.
            if (!hasColumn(connection, "simulations", "network")) {
                statement.execute("ALTER TABLE simulations ADD COLUMN network TEXT NOT NULL DEFAULT 'full'");
            }
        }
    }

    private static boolean hasColumn(Connection connection, String table, String column) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT name FROM pragma_table_info(?)")) {
            statement.setString(1, table);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    if (column.equalsIgnoreCase(rows.getString("name"))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static String readSchemaScript() throws SQLException {
        try (InputStream in = DBConnection.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new SQLException("schema.sql not found on the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SQLException("Could not read schema.sql", e);
        }
    }

    private static String stripComments(String sql) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : sql.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        return withoutComments.toString();
    }
}
