package supply.chain.management.config;

import supply.chain.management.util.AppLogger;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Central JDBC connection manager for MySQL supply_chain_db.
 * Reads configuration from config/db.properties, with environment variable overrides:
 * SCM_DB_URL, SCM_DB_USER, SCM_DB_PASSWORD.
 */
public final class DatabaseConfig {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/supply_chain_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String CONFIG_PATH = "config/db.properties";

    private static String dbUrl = DEFAULT_URL;
    private static String dbUser = DEFAULT_USER;
    private static String dbPassword = DEFAULT_PASSWORD;
    private static boolean driverLoaded = false;

    static {
        loadConfiguration();
    }

    private DatabaseConfig() {
    }

    public static synchronized void loadConfiguration() {
        Properties props = new Properties();
        File configFile = new File(CONFIG_PATH);
        if (configFile.exists()) {
            try (FileInputStream fis = new FileInputStream(configFile)) {
                props.load(fis);
            } catch (IOException e) {
                AppLogger.warn("Could not read " + CONFIG_PATH + ": " + e.getMessage());
            }
        }

        dbUrl = firstNonBlank(System.getenv("SCM_DB_URL"), props.getProperty("db.url"), DEFAULT_URL);
        dbUser = firstNonBlank(System.getenv("SCM_DB_USER"), props.getProperty("db.user"), DEFAULT_USER);
        String envPwd = System.getenv("SCM_DB_PASSWORD");
        if (envPwd != null) {
            dbPassword = envPwd;
        } else {
            dbPassword = props.getProperty("db.password", DEFAULT_PASSWORD);
        }
    }

    private static void ensureDriverLoaded() throws SQLException {
        if (!driverLoaded) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driverLoaded = true;
            } catch (ClassNotFoundException e) {
                throw new SQLException("MySQL JDBC driver (com.mysql.cj.jdbc.Driver) not found on classpath. " +
                        "Ensure lib/mysql-connector-j-9.5.0.jar is included.", e);
            }
        }
    }

    public static Connection getConnection() throws SQLException {
        ensureDriverLoaded();
        return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
    }

    public static boolean testConnection(StringBuilder errorOut) {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed() && conn.isValid(3);
        } catch (SQLException e) {
            if (errorOut != null) {
                errorOut.append(e.getMessage());
            }
            AppLogger.error("Database connection test failed", e);
            return false;
        }
    }

    public static String getDbUrl() {
        return dbUrl;
    }

    public static String getDbUser() {
        return dbUser;
    }

    public static void overrideCredentials(String url, String user, String password) {
        dbUrl = url;
        dbUser = user;
        dbPassword = password == null ? "" : password;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return "";
    }
}
