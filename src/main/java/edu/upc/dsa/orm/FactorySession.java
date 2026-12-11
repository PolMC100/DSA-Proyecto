package edu.upc.dsa.orm;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import edu.upc.dsa.db.ConexionBD;

/**
 * Crea sesiones del ORM. Cada sesión tiene su propia conexión con MariaDB.
 *
 * Los datos de conexión (url, usuario y contraseña) NO están en el código:
 * se leen de db.properties a través de {@link ConexionBD}.
 */
public final class FactorySession {

    private FactorySession() { }

    /** Abre una sesión con la BD configurada en db.properties. */
    public static Session openSession() {
        try {
            return new SessionImpl(ConexionBD.getConnection());
        } catch (IOException | SQLException e) {
            throw new OrmException("No se puede abrir la sesión con la BD: " + e.getMessage(), e);
        }
    }

    /** Abre una sesión con unos datos concretos (útil para pruebas). */
    public static Session openSession(String url, String usuario, String password) {
        try {
            Connection conn = DriverManager.getConnection(url, usuario, password);
            return new SessionImpl(conn);
        } catch (SQLException e) {
            throw new OrmException("No se puede abrir la sesión con " + url + ": " + e.getMessage(), e);
        }
    }
}
