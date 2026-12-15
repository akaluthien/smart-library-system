package com.smartlibrary.config;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sınırlı bir JDBC bağlantı havuzu ve MySQL işlem yardımcıları sağlar.
 */
public final class DatabaseManager {

    private static final Logger LOGGER = Logger.getLogger(DatabaseManager.class.getName());
    private static final int MAX_POOL_SIZE = 10;
    private static final BlockingQueue<Connection> POOL = new ArrayBlockingQueue<>(MAX_POOL_SIZE);
    private static volatile boolean shuttingDown = false;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL JDBC Sürücüsü (mysql-connector-j) bulunamadı.", e);
        }
    }

    private DatabaseManager() {
    }

    public static Connection getConnection() throws SQLException {
        shuttingDown = false;
        Connection physical = pollValidConnection();
        if (physical == null) {
            physical = createPhysicalConnection();
        }
        return wrapPooledConnection(physical);
    }

    private static Connection pollValidConnection() {
        Connection candidate;
        while ((candidate = POOL.poll()) != null) {
            try {
                if (!candidate.isClosed() && candidate.isValid(2)) {
                    if (!candidate.getAutoCommit()) {
                        candidate.setAutoCommit(true);
                    }
                    return candidate;
                }
            } catch (SQLException e) {
                LOGGER.log(Level.FINE, "Havuzdaki geçersiz bağlantı kapatılıyor.", e);
            }
            closePhysicalQuietly(candidate);
        }
        return null;
    }

    private static Connection createPhysicalConnection() throws SQLException {
        return DriverManager.getConnection(
                AppConfig.getDbUrl(),
                AppConfig.getDbUsername(),
                AppConfig.getDbPassword()
        );
    }

    private static Connection wrapPooledConnection(Connection physical) {
        AtomicBoolean returned = new AtomicBoolean(false);
        return (Connection) Proxy.newProxyInstance(
                DatabaseManager.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("close".equals(name) && method.getParameterCount() == 0) {
                        if (returned.compareAndSet(false, true)) {
                            releasePhysicalConnection(physical);
                        }
                        return null;
                    }
                    if ("isClosed".equals(name) && method.getParameterCount() == 0) {
                        return returned.get() || physical.isClosed();
                    }
                    if ("equals".equals(name) && method.getParameterCount() == 1) {
                        return proxy == args[0];
                    }
                    if ("hashCode".equals(name) && method.getParameterCount() == 0) {
                        return System.identityHashCode(proxy);
                    }
                    if ("toString".equals(name) && method.getParameterCount() == 0) {
                        return "PooledConnection(" + physical + ")";
                    }
                    if (returned.get()) {
                        throw new SQLException("Bağlantı havuza iade edilmiş (kapatılmış).");
                    }
                    try {
                        return method.invoke(physical, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                }
        );
    }

    private static void releasePhysicalConnection(Connection physical) {
        if (physical == null) {
            return;
        }
        if (shuttingDown) {
            closePhysicalQuietly(physical);
            return;
        }
        try {
            if (physical.isClosed()) {
                return;
            }
            if (!physical.getAutoCommit()) {
                rollbackQuietly(physical);
                physical.setAutoCommit(true);
            }
            if (!POOL.offer(physical)) {
                closePhysicalQuietly(physical);
            }
        } catch (SQLException e) {
            closePhysicalQuietly(physical);
        }
    }

    public static void shutdown() {
        shuttingDown = true;
        Connection conn;
        while ((conn = POOL.poll()) != null) {
            closePhysicalQuietly(conn);
        }
    }

    private static void closePhysicalQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    public static void testConnection() throws SQLException {
        try (Connection conn = getConnection();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT 1")) {
            if (!rs.next()) {
                throw new SQLException("Veritabanı doğrulama sorgusu sonuç döndürmedi.");
            }
        }
    }

    public static LocalDateTime getCurrentDbTime(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT NOW()");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Timestamp ts = rs.getTimestamp(1);
                if (ts != null) {
                    return ts.toLocalDateTime();
                }
            }
        }
        return LocalDateTime.now();
    }

    public static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long val = rs.getLong(column);
        return rs.wasNull() ? null : val;
    }

    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.getAutoCommit()) {
                    conn.rollback();
                }
            } catch (SQLException ignored) {
            }
        }
    }

    public static void restoreAutoCommitQuietly(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.getAutoCommit()) {
                    conn.setAutoCommit(true);
                }
            } catch (SQLException ignored) {
            }
        }
    }
}
