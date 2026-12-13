package edu.upc.dsa.orm;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Todos los métodos hacen lo mismo:
 * QueryHelper escribe el SQL con "?", se rellenan los "?" y se ejecuta.
 */
class SessionImpl implements Session {

    private final Connection conexion;

    SessionImpl(Connection conexion) {
        this.conexion = conexion;
    }

    /** INSERT INTO Jugador (idJugador, nombre, ...) VALUES (?, ?, ...) */
    @Override
    public void save(Object objeto) throws Exception {
        List<String> columnas = QueryHelper.getColumnas(objeto.getClass());
        try (PreparedStatement ps = conexion.prepareStatement(QueryHelper.createQueryINSERT(objeto))) {
            for (int i = 0; i < columnas.size(); i++) {
                ps.setObject(i + 1, valor(objeto, columnas.get(i)));
            }
            ps.executeUpdate();
        }
    }

    /** SELECT * FROM Jugador WHERE idJugador = ? */
    @Override
    public <T> T get(Class<T> clase, Object id) throws Exception {
        try (PreparedStatement ps = conexion.prepareStatement(QueryHelper.createQuerySELECT(clase))) {
            ps.setObject(1, id);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? crearObjeto(clase, rs) : null;
        }
    }

    /** UPDATE Jugador SET nombre = ?, ... WHERE idJugador = ?   (el id es el último "?") */
    @Override
    public void update(Object objeto) throws Exception {
        List<String> columnas = QueryHelper.getColumnas(objeto.getClass());
        try (PreparedStatement ps = conexion.prepareStatement(QueryHelper.createQueryUPDATE(objeto))) {
            for (int i = 1; i < columnas.size(); i++) {
                ps.setObject(i, valor(objeto, columnas.get(i)));
            }
            ps.setObject(columnas.size(), valor(objeto, columnas.get(0)));
            ps.executeUpdate();
        }
    }

    /** DELETE FROM Jugador WHERE idJugador = ? */
    @Override
    public void delete(Object objeto) throws Exception {
        Class<?> clase = objeto.getClass();
        try (PreparedStatement ps = conexion.prepareStatement(QueryHelper.createQueryDELETE(clase))) {
            ps.setObject(1, valor(objeto, QueryHelper.getClavePrimaria(clase)));
            ps.executeUpdate();
        }
    }

    /** SELECT * FROM Jugador   (es una búsqueda sin condiciones) */
    @Override
    public <T> List<T> findAll(Class<T> clase) throws Exception {
        return findAll(clase, Map.of());
    }

    /** SELECT * FROM Jugador WHERE usuario = ? */
    @Override
    public <T> List<T> findAll(Class<T> clase, Map<String, Object> condiciones) throws Exception {
        List<T> objetos = new ArrayList<>();
        String sql = QueryHelper.createQuerySELECTWhere(clase, condiciones.keySet());
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            int i = 1;
            for (Object valor : condiciones.values()) {
                ps.setObject(i++, valor);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                objetos.add(crearObjeto(clase, rs));
            }
        }
        return objetos;
    }

    @Override
    public void close() throws SQLException {
        conexion.close();
    }

    /** De fila a objeto: crea uno vacío y llama al setter de cada columna. */
    private static <T> T crearObjeto(Class<T> clase, ResultSet rs) throws Exception {
        T objeto = clase.getDeclaredConstructor().newInstance();
        for (String columna : QueryHelper.getColumnas(clase)) {
            ObjectHelper.setter(objeto, columna, rs.getObject(columna));
        }
        return objeto;
    }

    /** Valor que va en un "?". Los enum se guardan como texto. */
    private static Object valor(Object objeto, String columna) throws Exception {
        Object valor = ObjectHelper.getter(objeto, columna);
        return valor instanceof Enum ? valor.toString() : valor;
    }
}
