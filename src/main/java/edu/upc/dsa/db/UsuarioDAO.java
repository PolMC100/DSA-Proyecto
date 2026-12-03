package edu.upc.dsa.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Acceso a la tabla usuarios.
 * Usa PreparedStatement: los valores van como parámetros (?) y no se concatenan en el SQL,
 * así se evita la inyección SQL.
 */
public class UsuarioDAO {

    private static final String INSERT =
            "INSERT INTO usuarios (id, nombre, email, password) VALUES (?, ?, ?, ?)";

    /** Inserta un usuario y devuelve el número de filas insertadas (1 si ha ido bien). */
    public int insertarUsuario(Connection conn, String id, String nombre, String email, String password)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, id);
            ps.setString(2, nombre);
            ps.setString(3, email);
            ps.setString(4, password);
            return ps.executeUpdate();
        }
    }
}
