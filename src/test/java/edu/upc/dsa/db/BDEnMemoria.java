package edu.upc.dsa.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Para los tests: hace que la aplicación use H2 (en memoria) en vez de MariaDB. */
public final class BDEnMemoria {

    private BDEnMemoria() { }

    /** Crea vacías todas las tablas, con los mismos CREATE TABLE de sql/schema.sql. */
    public static void activar() throws Exception {
        System.setProperty(ConexionBD.PROPIEDAD_FICHERO, "/db-h2.properties");
        Matcher tablas = Pattern.compile("CREATE TABLE [^;]+").matcher(Files.readString(Path.of("sql/schema.sql")));
        try (Connection conexion = ConexionBD.getConnection(); Statement st = conexion.createStatement()) {
            st.execute("DROP ALL OBJECTS");
            while (tablas.find()) {
                st.execute(tablas.group());
            }
        }
    }

    public static void desactivar() {
        System.clearProperty(ConexionBD.PROPIEDAD_FICHERO);
    }
}
