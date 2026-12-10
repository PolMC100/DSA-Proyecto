package edu.upc.dsa.db;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Guarda en MariaDB los jugadores que se registran por la API (issue #50).
 *
 * Es "best effort": si no hay db.properties o la BD no responde, solo se escribe un aviso
 * en el log y el registro sigue funcionando en memoria como antes. Así los tests y las
 * máquinas sin base de datos no se rompen.
 *
 * La contraseña nunca se guarda en claro: se guarda un hash PBKDF2 con una sal aleatoria.
 *
 * Se puede desactivar con -Ddsa.bd.registro=false (lo hace Maven en los tests para no
 * llenar la BD de usuarios de prueba).
 */
public final class RegistroBD {

    private static final Logger LOGGER = LogManager.getLogger(RegistroBD.class);

    public static final String PROPIEDAD_ACTIVO = "dsa.bd.registro";

    private static final int ITERACIONES = 65536;
    private static final int BITS_HASH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private RegistroBD() { }

    public static boolean activo() {
        return Boolean.parseBoolean(System.getProperty(PROPIEDAD_ACTIVO, "true"));
    }

    /**
     * Inserta el jugador en la tabla usuarios con el mismo id (UUID) que tiene en memoria.
     * @return true si se ha guardado; false si la BD no está o ha fallado (nunca lanza excepción).
     */
    public static boolean guardarJugador(String id, String usuario, String password) {
        if (!activo()) return false;
        try (Connection conn = ConexionBD.getConnection()) {
            new UsuarioDAO().insertarUsuario(conn, id, usuario, null, hashPassword(password));
            LOGGER.info("Jugador {} guardado en MariaDB", id);
            return true;
        } catch (IOException | SQLException e) {
            LOGGER.warn("No se ha guardado el jugador {} en la BD (sigue registrado en memoria): {}", id, e.getMessage());
            return false;
        }
    }

    /** Guarda en la BD el cambio de nombre y/o contraseña (null = no cambia). Nunca lanza excepción. */
    public static boolean actualizarJugador(String id, String nombre, String password) {
        if (!activo() || (nombre == null && password == null)) return false;
        try (Connection conn = ConexionBD.getConnection()) {
            int filas = new UsuarioDAO().actualizarUsuario(conn, id, nombre,
                    password == null ? null : hashPassword(password));
            if (filas == 0) LOGGER.warn("El jugador {} no está en la tabla usuarios: no se ha actualizado", id);
            else LOGGER.info("Jugador {} actualizado en MariaDB", id);
            return filas > 0;
        } catch (IOException | SQLException e) {
            LOGGER.warn("No se ha actualizado el jugador {} en la BD: {}", id, e.getMessage());
            return false;
        }
    }

    /** Borra el jugador de la BD. Nunca lanza excepción. */
    public static boolean eliminarJugador(String id) {
        if (!activo()) return false;
        try (Connection conn = ConexionBD.getConnection()) {
            int filas = new UsuarioDAO().eliminarUsuario(conn, id);
            if (filas > 0) LOGGER.info("Jugador {} borrado de MariaDB", id);
            return filas > 0;
        } catch (IOException | SQLException e) {
            LOGGER.warn("No se ha borrado el jugador {} de la BD: {}", id, e.getMessage());
            return false;
        }
    }

    /** Formato: pbkdf2$iteraciones$salBase64$hashBase64 */
    public static String hashPassword(String password) {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        byte[] hash = pbkdf2(password, sal, ITERACIONES);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERACIONES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash);
    }

    /** Comprueba una contraseña contra un hash generado con {@link #hashPassword(String)}. */
    public static boolean comprobarPassword(String password, String guardado) {
        String[] partes = guardado == null ? new String[0] : guardado.split("\\$");
        if (partes.length != 4 || !partes[0].equals("pbkdf2")) return false;
        Base64.Decoder b64 = Base64.getDecoder();
        byte[] esperado = b64.decode(partes[3]);
        byte[] calculado = pbkdf2(password, b64.decode(partes[2]), Integer.parseInt(partes[1]));
        return java.security.MessageDigest.isEqual(esperado, calculado);
    }

    private static byte[] pbkdf2(String password, byte[] sal, int iteraciones) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), sal, iteraciones, BITS_HASH);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2 no disponible", e);
        }
    }
}
