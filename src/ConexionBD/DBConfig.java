package ConexionBD;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public final class DBConfig {
    private static final String FILE = "lotaip.properties";
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = DBConfig.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) throw new IllegalStateException("No se encontró " + FILE + " en el classpath.");
            try (InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                PROPS.load(r);
            }
            String driver = PROPS.getProperty("db.driver");
            if (driver != null && !driver.isBlank()) Class.forName(driver);
        } catch (Exception e) {
            throw new RuntimeException("Error cargando configuración de BD: " + e.getMessage(), e);
        }
    }

    private DBConfig(){}

    public static String url(){ return PROPS.getProperty("db.url"); }
    public static String user(){ return PROPS.getProperty("db.user"); }
    public static String password(){ return PROPS.getProperty("db.password"); }
    public static int poolSize(){ return Integer.parseInt(PROPS.getProperty("db.pool.size", "5")); }
    // Helper genérico
    public static String get(String key, String def){
        String v = PROPS.getProperty(key);
        return (v == null || v.isBlank()) ? def : v.trim();
    }
}
