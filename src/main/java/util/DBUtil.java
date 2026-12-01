package util;

import exception.DatabaseException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Database connection manager for SmartHire.
 * Configurable via system properties (DB_USER, DB_PASSWORD, DB_URL)
 * or environment variables (DB_USER, DB_PASSWORD, DB_URL).
 */
public class DBUtil {

    private static final Logger LOGGER = Logger.getLogger(DBUtil.class.getName());
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/smarthire?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "SmartHire@123";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {}
        try {
            Class.forName("org.mariadb.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {}
    }

    private DBUtil() {}

    /**
     * Obtains a new JDBC database connection to MariaDB / MySQL.
     *
     * @return active Connection object
     * @throws DatabaseException if connection establishment fails
     */
    public static Connection getConnection() throws DatabaseException {
        String url = System.getProperty("DB_URL");
        if (url == null || url.trim().isEmpty()) {
            url = System.getProperty("db.url");
        }
        if (url == null || url.trim().isEmpty()) {
            url = System.getenv("DB_URL");
        }
        if (url == null || url.trim().isEmpty()) {
            url = DEFAULT_URL;
        }

        String user = System.getProperty("DB_USER");
        if (user == null || user.trim().isEmpty()) {
            user = System.getProperty("db.user");
        }
        if (user == null || user.trim().isEmpty()) {
            user = System.getenv("DB_USER");
        }
        if (user == null || user.trim().isEmpty()) {
            user = DEFAULT_USER;
        }

        String password = System.getProperty("DB_PASSWORD");
        if (password == null || password.isEmpty()) {
            password = System.getProperty("db.password");
        }
        if (password == null || password.isEmpty()) {
            password = System.getenv("DB_PASSWORD");
        }
        if (password == null || password.isEmpty()) {
            password = System.getenv("db.password");
        }

        if (password != null && !password.isEmpty()) {
            String upper = password.toUpperCase();
            if (upper.contains("YOUR_ACTUAL_PASSWORD") || upper.contains("YOUR_REAL_PASSWORD") 
                    || upper.contains("YOUR_NEW_PASSWORD") || upper.contains("YOUR_PASSWORD") 
                    || upper.contains("YOUR_")) {
                throw new DatabaseException("Database configuration error: DB_PASSWORD environment variable or system property contains an unconfigured placeholder value. Please set a valid database password.");
            }
        } else {
            password = DEFAULT_PASSWORD;
        }

        try {
            return DriverManager.getConnection(url, user, password);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to establish JDBC connection to " + url + " as user " + user, e);
            throw new DatabaseException("Failed to establish JDBC Connection to " + url + " as user " + user + ": " + e.getMessage(), e);
        }
    }

    /**
     * Safely closes a JDBC connection.
     *
     * @param conn Connection to close
     */
    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Failed to close JDBC connection", e);
            }
        }
    }
}
