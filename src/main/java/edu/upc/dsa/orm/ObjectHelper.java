package edu.upc.dsa.orm;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Locale;

/**
 * Getter y setter "en caliente" por reflexión (issue #55).
 *
 * Lee y escribe un atributo de CUALQUIER objeto sabiendo solo su nombre:
 * {@code ObjectHelper.setter(e, "nombre", "Pepito")} equivale a {@code e.setNombre("Pepito")}.
 *
 * Reparto dentro del ORM:
 * <ul>
 *   <li>{@code QueryHelper} (issue #52) decide las columnas y monta el SQL con "?".</li>
 *   <li>ObjectHelper da el valor de cada "?" al guardar ({@link #getter}) y rellena
 *       el objeto con lo que devuelve la BD al leer ({@link #crearInstancia} + {@link #setter}).</li>
 * </ul>
 */
public final class ObjectHelper {

    private ObjectHelper() { }

    /** Llama a getX() o, si el atributo es booleano, a isX(). */
    public static Object getter(Object objeto, String atributo) {
        validar(objeto, atributo);
        Method getter = buscarGetter(objeto.getClass(), atributo);
        if (getter == null) {
            throw new IllegalArgumentException("No hay getter de " + atributo + " en " + objeto.getClass().getSimpleName());
        }
        return invocar(getter, objeto);
    }

    /**
     * Llama a setX(valor). Si el tipo que llega de la BD no es el del atributo, lo convierte:
     * números entre sí (un Long de MariaDB a int), número a boolean (TINYINT) y texto a enum.
     */
    public static void setter(Object objeto, String atributo, Object valor) {
        validar(objeto, atributo);
        Method setter = buscarSetter(objeto.getClass(), atributo);
        if (setter == null) {
            throw new IllegalArgumentException("No hay setter de " + atributo + " en " + objeto.getClass().getSimpleName());
        }
        invocar(setter, objeto, convertir(valor, setter.getParameterTypes()[0], atributo));
    }

    /** Crea un objeto vacío con el constructor sin parámetros (para rellenarlo al leer de la BD). */
    public static <T> T crearInstancia(Class<T> clase) {
        try {
            Constructor<T> constructor = clase.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(clase.getSimpleName() + " necesita un constructor sin parámetros", e);
        } catch (InvocationTargetException e) {
            throw relanzar(e);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No se ha podido crear " + clase.getSimpleName(), e);
        }
    }

    // --- Búsqueda de métodos por nombre ---

    private static Method buscarGetter(Class<?> clase, String atributo) {
        String sufijo = capitalizar(atributo);
        for (Method m : clase.getMethods()) {
            if (m.getParameterCount() != 0 || m.getReturnType() == void.class) continue;
            boolean esBooleano = m.getReturnType() == boolean.class || m.getReturnType() == Boolean.class;
            if (m.getName().equals("get" + sufijo) || esBooleano && m.getName().equals("is" + sufijo)) return m;
        }
        return null;
    }

    /** Si hay varios setX sobrecargados, prefiere el que recibe el tipo del atributo. */
    private static Method buscarSetter(Class<?> clase, String atributo) {
        String nombre = "set" + capitalizar(atributo);
        Class<?> tipoAtributo = tipoDelAtributo(clase, atributo);
        Method candidato = null;
        for (Method m : clase.getMethods()) {
            if (!m.getName().equals(nombre) || m.getParameterCount() != 1) continue;
            if (m.getParameterTypes()[0] == tipoAtributo) return m;
            if (candidato == null) candidato = m;
        }
        return candidato;
    }

    private static Class<?> tipoDelAtributo(Class<?> clase, String atributo) {
        for (Class<?> c = clase; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(atributo).getType();
            } catch (NoSuchFieldException e) {
                // Puede estar en la superclase.
            }
        }
        return null;
    }

    // --- Conversión de lo que devuelve JDBC al tipo del setter ---

    private static Object convertir(Object valor, Class<?> destino, String atributo) {
        if (valor == null) {
            if (destino.isPrimitive()) throw new IllegalArgumentException(atributo + " no admite null");
            return null;
        }
        Class<?> tipo = envoltorio(destino);
        if (tipo.isInstance(valor)) return valor;
        if (valor instanceof Number n) {
            if (tipo == Integer.class) return (int) entero(n, Integer.MIN_VALUE, Integer.MAX_VALUE, atributo);
            if (tipo == Long.class) return entero(n, Long.MIN_VALUE, Long.MAX_VALUE, atributo);
            if (tipo == Short.class) return (short) entero(n, Short.MIN_VALUE, Short.MAX_VALUE, atributo);
            if (tipo == Byte.class) return (byte) entero(n, Byte.MIN_VALUE, Byte.MAX_VALUE, atributo);
            if (tipo == Double.class) return n.doubleValue();
            if (tipo == Float.class) return n.floatValue();
            if (tipo == Boolean.class) return n.doubleValue() != 0;
        }
        if (tipo == String.class) return valor.toString();
        if (tipo.isEnum() && valor instanceof String texto) return enumDesdeTexto(tipo, texto, atributo);
        throw new IllegalArgumentException("No se puede poner un " + valor.getClass().getSimpleName()
                + " en " + atributo + " (" + destino.getSimpleName() + ")");
    }

    /** No recorta en silencio: 2.5 no pasa a ser 2 ni 300 pasa a ser 44 en un byte. */
    private static long entero(Number n, long min, long max, String atributo) {
        long v;
        try {
            v = new BigDecimal(n.toString()).longValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            throw new IllegalArgumentException(atributo + " debe ser un número entero: " + n, e);
        }
        if (v < min || v > max) throw new IllegalArgumentException(atributo + " está fuera de rango: " + n);
        return v;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumDesdeTexto(Class<?> tipo, String texto, String atributo) {
        try {
            return Enum.valueOf((Class<? extends Enum>) tipo, texto);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Valor no válido para " + atributo + ": " + texto, e);
        }
    }

    private static Class<?> envoltorio(Class<?> tipo) {
        if (tipo == int.class) return Integer.class;
        if (tipo == long.class) return Long.class;
        if (tipo == boolean.class) return Boolean.class;
        if (tipo == double.class) return Double.class;
        if (tipo == float.class) return Float.class;
        if (tipo == short.class) return Short.class;
        if (tipo == byte.class) return Byte.class;
        if (tipo == char.class) return Character.class;
        return tipo;
    }

    // --- Utilidades ---

    private static Object invocar(Method metodo, Object objeto, Object... argumentos) {
        try {
            return metodo.invoke(objeto, argumentos);
        } catch (InvocationTargetException e) {
            throw relanzar(e);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("No se puede acceder a " + metodo.getName(), e);
        }
    }

    /** Si el propio getter/setter lanza una excepción, llega tal cual y no envuelta. */
    private static RuntimeException relanzar(InvocationTargetException e) {
        Throwable causa = e.getCause();
        if (causa instanceof RuntimeException r) return r;
        if (causa instanceof Error err) throw err;
        return new IllegalStateException(causa);
    }

    private static void validar(Object objeto, String atributo) {
        if (objeto == null) throw new IllegalArgumentException("El objeto no puede ser null");
        if (atributo == null || atributo.isBlank()) throw new IllegalArgumentException("Falta el nombre del atributo");
    }

    private static String capitalizar(String atributo) {
        return atributo.substring(0, 1).toUpperCase(Locale.ROOT) + atributo.substring(1);
    }
}
