package sams.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import sams.exception.SamsException;

/**
 * Manages MySQL JDBC connections and initializes the SAMS database schema.
 */
public class DatabaseManager {
    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DB_NAME = "sams_db";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private final String host;
    private final String port;
    private final String dbName;
    private final String user;
    private final String password;

    public DatabaseManager() throws SamsException {
        Properties props = loadProperties();
        this.host = resolveSetting("SAMS_DB_HOST", props.getProperty("db.host"), DEFAULT_HOST);
        this.port = resolveSetting("SAMS_DB_PORT", props.getProperty("db.port"), DEFAULT_PORT);
        this.dbName = resolveSetting("SAMS_DB_NAME", props.getProperty("db.name"), DEFAULT_DB_NAME);
        this.user = resolveSetting("SAMS_DB_USER", props.getProperty("db.user"), DEFAULT_USER);
        this.password = resolveSetting("SAMS_DB_PASSWORD", props.getProperty("db.password"), DEFAULT_PASSWORD);

        validateIdentifier(this.dbName, "Database name");
        loadDriver();
    }

    public Connection getConnection() throws SQLException {
        String url = String.format(
                "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                host, port, dbName);
        return DriverManager.getConnection(url, user, password);
    }

    public void initializeSchema() throws SamsException {
        String serverUrl = String.format(
                "jdbc:mysql://%s:%s/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                host, port);

        try (Connection serverConn = DriverManager.getConnection(serverUrl, user, password);
             Statement stmt = serverConn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName + "`");
        } catch (SQLException e) {
            throw new SamsException("Unable to connect to MySQL server at "
                    + host + ":" + port + " (" + e.getMessage() + ").");
        }

        String[] ddlStatements = {
            "CREATE TABLE IF NOT EXISTS students ("
                + "student_id VARCHAR(50) PRIMARY KEY, "
                + "name VARCHAR(150) NOT NULL, "
                + "program VARCHAR(150) NOT NULL, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",
            "CREATE TABLE IF NOT EXISTS courses ("
                + "course_code VARCHAR(50) PRIMARY KEY, "
                + "title VARCHAR(150) NOT NULL, "
                + "credits INT NOT NULL CHECK (credits > 0), "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",
            "CREATE TABLE IF NOT EXISTS enrollments ("
                + "student_id VARCHAR(50) NOT NULL, "
                + "course_code VARCHAR(50) NOT NULL, "
                + "enrolled_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "PRIMARY KEY (student_id, course_code), "
                + "CONSTRAINT fk_enrollments_student "
                + "FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE, "
                + "CONSTRAINT fk_enrollments_course "
                + "FOREIGN KEY (course_code) REFERENCES courses(course_code) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS attendance_records ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "student_id VARCHAR(50) NOT NULL, "
                + "course_code VARCHAR(50) NOT NULL, "
                + "attendance_date VARCHAR(20) NOT NULL, "
                + "present BOOLEAN NOT NULL, "
                + "recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "CONSTRAINT uq_attendance_entry UNIQUE (student_id, course_code, attendance_date), "
                + "CONSTRAINT fk_attendance_enrollment "
                + "FOREIGN KEY (student_id, course_code) REFERENCES enrollments(student_id, course_code) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS examinations ("
                + "exam_id VARCHAR(50) PRIMARY KEY, "
                + "course_code VARCHAR(50) NOT NULL, "
                + "title VARCHAR(150) NOT NULL, "
                + "max_marks DOUBLE NOT NULL CHECK (max_marks > 0), "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "CONSTRAINT fk_examinations_course "
                + "FOREIGN KEY (course_code) REFERENCES courses(course_code) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS exam_results ("
                + "exam_id VARCHAR(50) NOT NULL, "
                + "student_id VARCHAR(50) NOT NULL, "
                + "marks_obtained DOUBLE NOT NULL CHECK (marks_obtained >= 0), "
                + "recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "PRIMARY KEY (exam_id, student_id), "
                + "CONSTRAINT fk_results_exam "
                + "FOREIGN KEY (exam_id) REFERENCES examinations(exam_id) ON DELETE CASCADE, "
                + "CONSTRAINT fk_results_student "
                + "FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE)"
        };

        try (Connection dbConn = getConnection();
             Statement stmt = dbConn.createStatement()) {
            for (String ddl : ddlStatements) {
                stmt.executeUpdate(ddl);
            }
        } catch (SQLException e) {
            throw new SamsException("Failed to initialize database tables: " + e.getMessage());
        }
    }

    public String getDatabaseName() {
        return dbName;
    }

    private void loadDriver() throws SamsException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SamsException("MySQL JDBC driver not found on classpath. "
                    + "Include lib/mysql-connector-j-9.2.0.jar when running SAMS.");
        }
    }

    private Properties loadProperties() throws SamsException {
        Properties props = new Properties();
        Path configPath = Paths.get("db.properties");
        if (Files.exists(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                props.load(in);
            } catch (IOException e) {
                throw new SamsException("Failed to read db.properties: " + e.getMessage());
            }
        }
        return props;
    }

    private String resolveSetting(String envKey, String propValue, String defaultValue) {
        String env = System.getenv(envKey);
        if (env != null) {
            return env.trim();
        }
        if (propValue != null) {
            return propValue.trim();
        }
        return defaultValue;
    }

    private void validateIdentifier(String identifier, String label) throws SamsException {
        if (identifier == null || !identifier.matches("[A-Za-z0-9_]+")) {
            throw new SamsException(label + " must contain only letters, digits, or underscores.");
        }
    }
}
