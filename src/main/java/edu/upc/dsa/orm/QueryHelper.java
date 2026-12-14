package edu.upc.dsa.orm;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.StringJoiner;

/**
 * Generador de SQL del ORM (issue #52).
 *
 * Construye las sentencias para CUALQUIER clase leyendo sus atributos por reflexión.
 * Convenciones (las mismas que explica el profesor):
 * <ul>
 *   <li>La tabla se llama igual que la clase (Jugador -> tabla Jugador).</li>
 *   <li>Cada columna se llama igual que el atributo.</li>
 *   <li>El PRIMER atributo declarado es la clave primaria (el id).</li>
 * </ul>
 * Los valores nunca se pegan dentro del texto: cada valor es un "?" que después
 * rellena un PreparedStatement, así no hay inyección SQL.
 * Solo se mapean atributos "simples" (números, boolean, String, char, enums);
 * los static, transient y los objetos o listas (p. ej. Inventario) se ignoran.
 */
public final class QueryHelper {

    private QueryHelper() { }

    /** INSERT INTO Clase (a, b, c) VALUES (?, ?, ?) */
    public static String createQueryINSERT(Object entity) {
        List<String> campos = getColumnas(entity.getClass());
        StringJoiner columnas = new StringJoiner(", ", " (", ")");
        StringJoiner huecos = new StringJoiner(", ", " VALUES (", ")");
        for (String campo : campos) {
            columnas.add(campo);
            huecos.add("?");
        }
        return "INSERT INTO " + getTabla(entity.getClass()) + columnas + huecos;
    }

    /** SELECT * FROM Clase WHERE id = ? */
    public static String createQuerySELECT(Class<?> clase) {
        return "SELECT * FROM " + getTabla(clase) + " WHERE " + getClavePrimaria(clase) + " = ?";
    }

    /** SELECT * FROM Clase */
    public static String createQuerySELECTAll(Class<?> clase) {
        return "SELECT * FROM " + getTabla(clase);
    }

    /**
     * SELECT * FROM Clase WHERE a = ? AND b = ?
     * Los nombres de las columnas se comprueban contra los atributos de la clase,
     * así nunca entra en el SQL un nombre que no sea un atributo (sin inyección SQL).
     */
    public static String createQuerySELECTWhere(Class<?> clase, Collection<String> columnas) {
        if (columnas == null || columnas.isEmpty()) return createQuerySELECTAll(clase);
        List<String> validas = getColumnas(clase);
        StringJoiner where = new StringJoiner(" AND ", " WHERE ", "");
        for (String columna : columnas) {
            if (!validas.contains(columna)) {
                throw new IllegalArgumentException(columna + " no es un atributo de " + clase.getSimpleName());
            }
            where.add(columna + " = ?");
        }
        return createQuerySELECTAll(clase) + where;
    }

    /** UPDATE Clase SET b = ?, c = ? WHERE id = ?  (el id va el último) */
    public static String createQueryUPDATE(Object entity) {
        Class<?> clase = entity.getClass();
        List<String> campos = getColumnas(clase);
        StringJoiner set = new StringJoiner(", ");
        for (String campo : campos.subList(1, campos.size())) {
            set.add(campo + " = ?");
        }
        return "UPDATE " + getTabla(clase) + " SET " + set + " WHERE " + campos.get(0) + " = ?";
    }

    /** DELETE FROM Clase WHERE id = ? */
    public static String createQueryDELETE(Class<?> clase) {
        return "DELETE FROM " + getTabla(clase) + " WHERE " + getClavePrimaria(clase) + " = ?";
    }

    public static String getTabla(Class<?> clase) {
        return clase.getSimpleName();
    }

    public static String getClavePrimaria(Class<?> clase) {
        return getColumnas(clase).get(0);
    }

    /**
     * Nombres de las columnas en el orden en que están declarados los atributos.
     * Es el mismo orden en que hay que rellenar los "?" del INSERT.
     */
    public static List<String> getColumnas(Class<?> clase) {
        List<String> columnas = new ArrayList<>();
        for (Field f : clase.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (Modifier.isStatic(mod) || Modifier.isTransient(mod) || f.isSynthetic()) continue;
            if (!esSimple(f.getType())) continue;
            columnas.add(f.getName());
        }
        if (columnas.isEmpty()) {
            throw new IllegalArgumentException("La clase " + clase.getSimpleName() + " no tiene atributos que guardar");
        }
        return columnas;
    }

    private static boolean esSimple(Class<?> tipo) {
        return tipo.isPrimitive() || tipo.isEnum()
                || tipo == String.class || tipo == Character.class || tipo == Boolean.class
                || Number.class.isAssignableFrom(tipo);
    }
}
