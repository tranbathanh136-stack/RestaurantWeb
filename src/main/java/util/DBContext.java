package util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Quản lý kết nối JDBC MySQL 8.x đọc cấu hình từ classpath: db.properties.
 */
public final class DBContext {

    private static final String DEFAULT_PARAMS =
            "useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&useSSL=false&allowPublicKeyRetrieval=true";

    private static final String JDBC_URL;
    private static final String DB_USER;
    private static final String DB_PASSWORD;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Không tìm thấy MySQL JDBC Driver (com.mysql.cj.jdbc.Driver).", e);
        }

        Properties props = loadProperties();
        String host = props.getProperty("db.host", "localhost").trim();
        String port = props.getProperty("db.port", "3306").trim();
        String name = props.getProperty("db.name", "restaurant_web_order").trim();
        String params = props.getProperty("db.params", DEFAULT_PARAMS).trim();

        JDBC_URL = "jdbc:mysql://" + host + ":" + port + "/" + name + "?" + params;
        DB_USER = props.getProperty("db.username", "root").trim();
        DB_PASSWORD = props.getProperty("db.password", "");
    }

    private DBContext() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = DBContext.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
                return props;
            }
        } catch (IOException e) {
            throw new IllegalStateException("Lỗi đọc file db.properties.", e);
        }

        // Fallback đọc db.properties.example nếu thành viên chưa kịp copy db.properties
        try (InputStream fallback = DBContext.class.getClassLoader().getResourceAsStream("db.properties.example")) {
            if (fallback != null) {
                props.load(fallback);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Lỗi đọc file db.properties.example.", e);
        }
        return props;
    }

    /**
     * Mở kết nối mới tới MySQL. Luôn đóng bằng try-with-resources hoặc trong finally của BO Transaction.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD);
    }

    /**
     * Hỗ trợ rollback an toàn trong khối catch của JDBC Transaction.
     */
    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Ignore rollback failure
            }
        }
    }

    /**
     * Khôi phục autoCommit=true và đóng kết nối an toàn trong khối finally.
     */
    public static void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.getAutoCommit()) {
                    conn.setAutoCommit(true);
                }
            } catch (SQLException ignored) {
                // Ignore reset failure
            }
            try {
                conn.close();
            } catch (SQLException ignored) {
                // Ignore close failure
            }
        }
    }
}
