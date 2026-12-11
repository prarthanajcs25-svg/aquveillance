package com.aquveillance.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens JDBC connections. Settings come from db.properties (working folder first, then the
 * classpath) and can be overridden with -Ddb.url / -Ddb.user / -Ddb.password.
 */
public final class DBConnection {
    private static final Properties PROPS = new Properties();

    static {
        PROPS.setProperty("db.url", "jdbc:mysql://localhost:3306/aquveillance?useSSL=false&allowPublicKeyRetrieval=true");
        PROPS.setProperty("db.user", "root");
        PROPS.setProperty("db.password", "");
        try (InputStream in = new FileInputStream("db.properties")) {
            PROPS.load(in);
        } catch (IOException notInWorkingFolder) {
            try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
                if (in != null) PROPS.load(in);
            } catch (IOException ignored) {
                // fall back to defaults above
            }
        }
    }

    private DBConnection() { }

    private static String get(String key) {
        return System.getProperty(key, PROPS.getProperty(key));
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(get("db.url"), get("db.user"), get("db.password"));
    }

    public static String describe() { return get("db.url"); }
}
