package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConfig {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/ar_lab";
    private static final String DEFAULT_USER = "postgres";

    private final String url;
    private final String user;
    private final String password;

    public DatabaseConfig() {
        Properties props = loadProperties();
        this.url = resolve(props, "db.url", "AR_LAB_DB_URL", DEFAULT_URL);
        this.user = resolve(props, "db.user", "AR_LAB_DB_USER", DEFAULT_USER);
        this.password = resolve(props, "db.password", "AR_LAB_DB_PASSWORD", "");
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        Path cfg = Path.of("config", "database.properties");
        if (Files.exists(cfg)) {
            try (InputStream in = Files.newInputStream(cfg)) {
                props.load(in);
                return props;
            } catch (IOException e) {
                throw new IllegalStateException("Не удалось прочитать config/database.properties", e);
            }
        }
        try (InputStream in = DatabaseConfig.class
                .getResourceAsStream("/config/database.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать config/database.properties из classpath", e);
        }
        return props;
    }

    private static String resolve(Properties props, String fileKey, String envKey, String def) {
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String file = props.getProperty(fileKey);
        if (file != null && !file.isBlank()) {
            return file.trim();
        }
        return def;
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }
}