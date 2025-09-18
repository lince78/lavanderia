package ConexionBD;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public final class DB {
    private static HikariDataSource ds;

    static {
        // Opcional: fuerza IPv4 (ayuda con ciertos ISPs)
        System.setProperty("java.net.preferIPv4Stack", "true");

        // Cargar driver explícitamente
        try { Class.forName("org.postgresql.Driver"); }
        catch (ClassNotFoundException e) {
            throw new RuntimeException("Driver PostgreSQL no encontrado en Libraries.", e);
        }

        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(DBConfig.url());
        cfg.setUsername(DBConfig.user());
        cfg.setPassword(DBConfig.password());
        cfg.setMaximumPoolSize(intProp("db.pool.max", 5));
        cfg.setMinimumIdle(intProp("db.pool.min", 2));
        cfg.setIdleTimeout(longProp("db.pool.idleTimeoutMs", 300_000L));
        cfg.setConnectionTimeout(longProp("db.pool.connectionTimeoutMs", 10_000L));
        cfg.setMaxLifetime(longProp("db.pool.maxLifetimeMs", 1_800_000L));
        cfg.setPoolName("LOTAIP-Hikari");
        cfg.addDataSourceProperty("applicationName", "LOTAIP-Desktop");
        // Para PgBouncer en modo transaction, ya ayudamos con preferQueryMode=simple en la URL.

        ds = new HikariDataSource(cfg);
    }

    private DB(){}

    public static Connection getConnection() throws SQLException {
        return ds.getConnection();
    }

    public static boolean testConnection() {
        try (Connection c = getConnection()) { return c != null && !c.isClosed(); }
        catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static String testConnectionMessage() {
        try (Connection c = getConnection()) { return "Conexión exitosa."; }
        catch (SQLException e) {
            Throwable root=e; while(root.getCause()!=null) root=root.getCause();
            return "Error de conexión: " + root.getClass().getSimpleName() + " - " + root.getMessage();
        }
    }

    public static void shutdown() { if (ds != null) ds.close(); }

    private static int intProp(String k, int def){
        try { return Integer.parseInt(DBConfig.get(k, String.valueOf(def))); } catch (Exception e){ return def; }
    }
    private static long longProp(String k, long def){
        try { return Long.parseLong(DBConfig.get(k, String.valueOf(def))); } catch (Exception e){ return def; }
    }
}
