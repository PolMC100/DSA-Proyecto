package edu.upc.dsa.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla usuarios.
 * Usa PreparedStatement: los valores van como parámetros (?) y no se concatenan en el SQL,
 * así se evita la inyección SQL.
 */
public class UsuarioDAO {

    private static final String INSERT =
            "INSERT INTO usuarios (id, nombre, email, password) VALUES (?, ?, ?, ?)";

    /** La contraseña NO se lee: este SELECT es para enseñar los usuarios. */
    private static final String SELECT_TODOS =
            "SELECT id, nombre, email, fecha_registro FROM usuarios ORDER BY fecha_registro, nombre";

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

    /**
     * Cambia el nombre y/o la contraseña (ya en hash) del usuario. Lo que sea null no se toca.
     * Devuelve las filas modificadas (0 si el usuario no está en la tabla).
     */
    public int actualizarUsuario(Connection conn, String id, String nombre, String passwordHash) throws SQLException {
        if (nombre == null && passwordHash == null) return 0;
        String sql = nombre != null && passwordHash != null ? "UPDATE usuarios SET nombre = ?, password = ? WHERE id = ?"
                : nombre != null ? "UPDATE usuarios SET nombre = ? WHERE id = ?"
                : "UPDATE usuarios SET password = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            if (nombre != null) ps.setString(i++, nombre);
            if (passwordHash != null) ps.setString(i++, passwordHash);
            ps.setString(i, id);
            return ps.executeUpdate();
        }
    }

    /** Borra el usuario. Devuelve las filas borradas (0 si no estaba). */
    public int eliminarUsuario(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM usuarios WHERE id = ?")) {
            ps.setString(1, id);
            return ps.executeUpdate();
        }
    }

    /** Todos los usuarios guardados en la tabla, sin la contraseña. */
    public List<UsuarioBD> listarUsuarios(Connection conn) throws SQLException {
        List<UsuarioBD> usuarios = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp fecha = rs.getTimestamp("fecha_registro");
                usuarios.add(new UsuarioBD(rs.getString("id"), rs.getString("nombre"), rs.getString("email"),
                        fecha == null ? null : fecha.toLocalDateTime().toString()));
            }
        }
        return usuarios;
    }

    /** Fila de la tabla usuarios tal como se enseña por la API (sin contraseña). */
    public static class UsuarioBD {
        private String id;
        private String nombre;
        private String email;
        private String fechaRegistro;

        public UsuarioBD() { }

        public UsuarioBD(String id, String nombre, String email, String fechaRegistro) {
            this.id = id;
            this.nombre = nombre;
            this.email = email;
            this.fechaRegistro = fechaRegistro;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFechaRegistro() { return fechaRegistro; }
        public void setFechaRegistro(String fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    }
}
