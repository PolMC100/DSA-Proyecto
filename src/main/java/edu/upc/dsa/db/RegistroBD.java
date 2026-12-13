package edu.upc.dsa.db;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import edu.upc.dsa.domain.models.Jugador;

/**
 * Registro y login contra MariaDB (issues #50 y #57). Los datos los guarda {@link UsuarioDAO} con el ORM.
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

    /** Guarda un jugador recién registrado. Devuelve false si la BD no está o ha fallado. */
    public static boolean guardarJugador(Jugador jugador) {
        if (!activo()) return false;
        try {
            new UsuarioDAO().guardar(conHash(jugador));
            LOGGER.info("Jugador {} guardado en MariaDB", jugador.getIdJugador());
            return true;
        } catch (Exception e) {
            LOGGER.warn("No se ha guardado el jugador {} en la BD (sigue en memoria): {}", jugador.getIdJugador(), e.getMessage());
            return false;
        }
    }

    /** Para no registrar dos veces el mismo usuario aunque se haya reiniciado el servidor. */
    public static boolean existeUsuario(String usuario) {
        return buscar(usuario) != null;
    }

    /**
     * Login contra la BD (issue #57): busca el usuario y compara la contraseña con el hash guardado.
     * Devuelve el jugador, o null si no existe, la contraseña está mal o no hay BD.
     */
    public static Jugador login(String usuario, String password) {
        Jugador jugador = buscar(usuario);
        if (jugador == null || password == null || !comprobarPassword(password, jugador.getPassword())) return null;
        jugador.setPassword(password); // en memoria se trabaja con la contraseña, no con el hash
        return jugador;
    }

    /** Guarda los cambios de un jugador registrado. Devuelve false si la BD no está o ha fallado. */
    public static boolean actualizarJugador(Jugador jugador) {
        if (!activo() || jugador.getUsuario() == null) return false; // sin usuario no está en la BD
        try {
            new UsuarioDAO().actualizar(conHash(jugador));
            return true;
        } catch (Exception e) {
            LOGGER.warn("No se ha actualizado el jugador {} en la BD: {}", jugador.getIdJugador(), e.getMessage());
            return false;
        }
    }

    /** Borra el jugador. Devuelve false si no estaba, o si la BD no está o ha fallado. */
    public static boolean eliminarJugador(String id) {
        if (!activo()) return false;
        try {
            UsuarioDAO dao = new UsuarioDAO();
            Jugador jugador = dao.buscarPorId(id);
            if (jugador == null) return false;
            dao.eliminar(jugador);
            return true;
        } catch (Exception e) {
            LOGGER.warn("No se ha borrado el jugador {} de la BD: {}", id, e.getMessage());
            return false;
        }
    }

    private static Jugador buscar(String usuario) {
        if (!activo() || usuario == null) return null;
        try {
            return new UsuarioDAO().buscarPorUsuario(usuario.trim().toLowerCase(Locale.ROOT));
        } catch (Exception e) {
            LOGGER.warn("No se puede consultar la BD (se usa la memoria): {}", e.getMessage());
            return null;
        }
    }

    /** Copia del jugador con el hash en lugar de la contraseña: es lo que se guarda en la BD. */
    private static Jugador conHash(Jugador jugador) {
        Jugador copia = new Jugador(jugador);
        copia.setPassword(hashPassword(jugador.getPassword()));
        return copia;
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
