package edu.upc.dsa.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Abre conexiones JDBC con MariaDB.
 * Los datos de conexión se leen de db.properties (en el classpath), nunca van escritos en el código.
 */
public final class ConexionBD {

    private static final String FICHERO = "/db.properties";

    private ConexionBD() { }

    /** Lee db.url, db.user y db.password del fichero de configuración. */
    public static Properties cargarConfiguracion() throws IOException {
        try (InputStream in = ConexionBD.class.getResourceAsStream(FICHERO)) {
            if (in == null) {
                throw new IOException("No se encuentra " + FICHERO
                        + ": copia db.properties.example como db.properties y pon tus datos.");
            }
            Properties p = new Properties();
            p.load(in);
            return p;
        }
    }

    /** Devuelve una conexión nueva; quien la pide debe cerrarla (try-with-resources). */
    public static Connection getConnection() throws IOException, SQLException {
        Properties p = cargarConfiguracion();
        return DriverManager.getConnection(
                p.getProperty("db.url"), p.getProperty("db.user"), p.getProperty("db.password"));
    }
}
