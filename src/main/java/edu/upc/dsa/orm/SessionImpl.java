package edu.upc.dsa.orm;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Implementación de {@link Session} con JDBC.
 *
 * Cada método hace siempre los mismos 3 pasos:
 * <ol>
 *   <li>Pide el SQL a {@link QueryHelper} (con "?" en vez de valores).</li>
 *   <li>Rellena los "?" con {@link ObjectHelper#getter} en un PreparedStatement.</li>
 *   <li>Al leer, crea objetos vacíos y los rellena con {@link ObjectHelper#setter}.</li>
 * </ol>
 */
public class SessionImpl implements Session {

    private static final Logger LOGGER = LogManager.getLogger(SessionImpl.class);

    private final Connection conn;

    public SessionImpl(Connection conn) {
        if (conn == null) throw new IllegalArgumentException("La sesión necesita una conexión");
        this.conn = conn;
    }

    @Override
    public void save(Object entity) {
        String sql = QueryHelper.createQueryINSERT(entity);
        List<String> columnas = QueryHelper.getColumnas(entity.getClass());
        Object[] valores = new Object[columnas.size()];
        for (int i = 0; i < columnas.size(); i++) {
            valores[i] = ObjectHelper.getter(entity, columnas.get(i));
        }
        ejecutarUpdate(sql, valores);
    }

    @Override
    public void update(Object entity) {
        String sql = QueryHelper.createQueryUPDATE(entity);
        List<String> columnas = QueryHelper.getColumnas(entity.getClass());
        // En el UPDATE el id va el último: SET b = ?, c = ? WHERE id = ?
        Object[] valores = new Object[columnas.size()];
        for (int i = 1; i < columnas.size(); i++) {
            valores[i - 1] = ObjectHelper.getter(entity, columnas.get(i));
        }
        valores[columnas.size() - 1] = ObjectHelper.getter(entity, columnas.get(0));
        ejecutarUpdate(sql, valores);
    }

    @Override
    public void delete(Object entity) {
        Class<?> clase = entity.getClass();
        Object id = ObjectHelper.getter(entity, QueryHelper.getClavePrimaria(clase));
        ejecutarUpdate(QueryHelper.createQueryDELETE(clase), id);
    }

    @Override
    public <T> T get(Class<T> clase, Object id) {
        List<T> filas = consultar(clase, QueryHelper.createQuerySELECT(clase), id);
        return filas.isEmpty() ? null : filas.get(0);
    }

    @Override
    public <T> List<T> findAll(Class<T> clase) {
        return consultar(clase, QueryHelper.createQuerySELECTAll(clase));
    }

    @Override
    public <T> List<T> findAll(Class<T> clase, Map<String, Object> condiciones) {
        String sql = QueryHelper.createQuerySELECTWhere(clase, condiciones.keySet());
        return consultar(clase, sql, condiciones.values().toArray());
    }

    @Override
    public void close() {
        try {
            conn.close();
        } catch (SQLException e) {
            LOGGER.warn("No se ha podido cerrar la conexión: {}", e.getMessage());
        }
    }

    // --- Pasos comunes ---

    private void ejecutarUpdate(String sql, Object... valores) {
        LOGGER.debug("ORM: {}", sql);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            rellenar(ps, valores);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new OrmException("Error al ejecutar " + sql + ": " + e.getMessage(), e);
        }
    }

    private <T> List<T> consultar(Class<T> clase, String sql, Object... valores) {
        LOGGER.debug("ORM: {}", sql);
        List<String> atributos = QueryHelper.getColumnas(clase);
        List<T> resultado = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            rellenar(ps, valores);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                while (rs.next()) {
                    T objeto = ObjectHelper.crearInstancia(clase);
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        String columna = meta.getColumnLabel(i);
                        // Solo se rellenan las columnas que son atributos de la clase.
                        String atributo = buscarAtributo(atributos, columna);
                        if (atributo != null) ObjectHelper.setter(objeto, atributo, rs.getObject(i));
                    }
                    resultado.add(objeto);
                }
            }
        } catch (SQLException e) {
            throw new OrmException("Error al ejecutar " + sql + ": " + e.getMessage(), e);
        }
        return resultado;
    }

    /** Pone cada valor en su "?" (empiezan en 1). Los enums se guardan como texto. */
    private static void rellenar(PreparedStatement ps, Object... valores) throws SQLException {
        for (int i = 0; i < valores.length; i++) {
            Object valor = valores[i];
            if (valor instanceof Enum<?> e) valor = e.name();
            if (valor instanceof Character c) valor = c.toString();
            ps.setObject(i + 1, valor);
        }
    }

    /** MariaDB puede devolver el nombre de la columna con otras mayúsculas. */
    private static String buscarAtributo(List<String> atributos, String columna) {
        for (String atributo : atributos) {
            if (atributo.equalsIgnoreCase(columna)) return atributo;
        }
        return null;
    }
}
