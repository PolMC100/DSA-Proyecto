package edu.upc.dsa.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import org.junit.Assume;
import org.junit.Test;

/**
 * Prueba de integración con MariaDB.
 * Si no hay db.properties o la BD no responde, el test se salta (no falla),
 * para que mvn test funcione también en máquinas sin base de datos.
 */
public class UsuarioDAOTest {

    private Connection conectarOSaltar() {
        try {
            return ConexionBD.getConnection();
        } catch (Exception e) {
            Assume.assumeNoException("Sin acceso a la BD, se salta el test: " + e.getMessage(), e);
            return null;
        }
    }

    @Test
    public void insertarUsuarioYLeerlo() throws Exception {
        try (Connection conn = conectarOSaltar()) {
            String id = UUID.randomUUID().toString();
            try {
                int filas = new UsuarioDAO().insertarUsuario(conn, id, "Test", "test-" + id + "@dsa.local", "x");
                assertEquals(1, filas);

                try (PreparedStatement ps = conn.prepareStatement("SELECT nombre FROM usuarios WHERE id = ?")) {
                    ps.setString(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        assertTrue(rs.next());
                        assertEquals("Test", rs.getString("nombre"));
                    }
                }
            } finally {
                // Dejamos la tabla como estaba.
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM usuarios WHERE id = ?")) {
                    ps.setString(1, id);
                    ps.executeUpdate();
                }
            }
        }
    }
}
