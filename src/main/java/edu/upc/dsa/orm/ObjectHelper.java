package edu.upc.dsa.orm;

import java.lang.reflect.Method;

/**
 * Lee y escribe un atributo de cualquier objeto sabiendo solo su nombre (issue #55).
 * getter(jugador, "nombre") es lo mismo que jugador.getNombre().
 */
public final class ObjectHelper {

    private ObjectHelper() { }

    /** Busca el método getX (o isX, si es un boolean) y lo ejecuta. */
    public static Object getter(Object objeto, String atributo) throws Exception {
        String nombre = primeraEnMayuscula(atributo);
        for (Method metodo : objeto.getClass().getMethods()) {
            boolean esGetter = metodo.getName().equals("get" + nombre) || metodo.getName().equals("is" + nombre);
            if (esGetter && metodo.getParameterCount() == 0) {
                return metodo.invoke(objeto);
            }
        }
        throw new NoSuchMethodException("No hay getter de " + atributo);
    }

    /** Busca el método setX y lo ejecuta con ese valor. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void setter(Object objeto, String atributo, Object valor) throws Exception {
        String nombre = primeraEnMayuscula(atributo);
        for (Method metodo : objeto.getClass().getMethods()) {
            if (metodo.getName().equals("set" + nombre) && metodo.getParameterCount() == 1) {
                // Los enum se guardan como texto en la BD: "EN_CURSO" -> Estado.EN_CURSO
                Class<?> tipo = metodo.getParameterTypes()[0];
                if (tipo.isEnum() && valor != null) valor = Enum.valueOf((Class) tipo, valor.toString());
                metodo.invoke(objeto, valor);
                return;
            }
        }
        throw new NoSuchMethodException("No hay setter de " + atributo);
    }

    /** "nombre" -> "Nombre", para formar "getNombre" y "setNombre". */
    private static String primeraEnMayuscula(String texto) {
        return texto.substring(0, 1).toUpperCase() + texto.substring(1);
    }
}
