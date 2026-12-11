package edu.upc.dsa.orm;

/** Error del ORM (normalmente una SQLException por debajo). No hay que declararla en cada método. */
public class OrmException extends RuntimeException {

    public OrmException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
