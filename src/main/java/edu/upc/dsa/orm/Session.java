package edu.upc.dsa.orm;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Guarda y lee cualquier objeto de la BD sin escribir SQL (issue #56).
 * Hay que cerrarla siempre, en un finally:
 * <pre>
 * Session session = null;
 * try {
 *     session = FactorySession.openSession();
 *     session.save(jugador);
 * } finally {
 *     if (session != null) session.close();
 * }
 * </pre>
 */
public interface Session extends AutoCloseable {

    void save(Object objeto) throws Exception;

    /** Devuelve null si no hay ninguna fila con ese id. */
    <T> T get(Class<T> clase, Object id) throws Exception;

    void update(Object objeto) throws Exception;

    void delete(Object objeto) throws Exception;

    <T> List<T> findAll(Class<T> clase) throws Exception;

    /** Solo las filas que cumplen las condiciones. Ejemplo: Map.of("usuario", "pepito") */
    <T> List<T> findAll(Class<T> clase, Map<String, Object> condiciones) throws Exception;

    @Override
    void close() throws SQLException;
}
