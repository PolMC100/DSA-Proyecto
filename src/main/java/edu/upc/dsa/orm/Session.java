package edu.upc.dsa.orm;

import java.util.List;
import java.util.Map;

/**
 * Sesión del ORM: guarda, lee, actualiza y borra objetos en la BD sin escribir SQL a mano.
 *
 * Es la misma idea que explica el profesor: el DAO no conoce el SQL, solo llama a
 * {@code session.save(partida)} y la sesión monta la sentencia con {@link QueryHelper}
 * y lee/escribe los atributos con {@link ObjectHelper}.
 *
 * Se abre con {@link FactorySession#openSession()} y se cierra al acabar
 * (es AutoCloseable, así que se puede usar en un try-with-resources).
 */
public interface Session extends AutoCloseable {

    /** INSERT del objeto: una fila con un valor por atributo. */
    void save(Object entity);

    /** UPDATE de todos los atributos menos el id, buscando la fila por el id (primer atributo). */
    void update(Object entity);

    /** DELETE de la fila cuyo id es el del objeto. */
    void delete(Object entity);

    /** SELECT por id. Devuelve null si no hay ninguna fila con ese id. */
    <T> T get(Class<T> clase, Object id);

    /** SELECT de todas las filas de la tabla de la clase. */
    <T> List<T> findAll(Class<T> clase);

    /** SELECT con condiciones "columna = valor" unidas con AND, p. ej. {idPartida: "abc"}. */
    <T> List<T> findAll(Class<T> clase, Map<String, Object> condiciones);

    /** Cierra la conexión con la BD. */
    @Override
    void close();
}
