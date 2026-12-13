package edu.upc.dsa.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

/** Para los tests: hace que la aplicación use H2 (en memoria) en vez de MariaDB. */
final class BDEnMemoria {

    private BDEnMemoria() { }

    /** Crea la tabla Jugador vacía con el mismo CREATE TABLE de sql/schema.sql. */
    static void activar() throws Exception {
        System.setProperty(ConexionBD.PROPIEDAD_FICHERO, "/db-h2.properties");
        String schema = Files.readString(Path.of("sql/schema.sql"));
        int inicio = schema.indexOf("CREATE TABLE IF NOT EXISTS Jugador ");
        String crearTabla = schema.substring(inicio, schema.indexOf(';', inicio));
        try (Connection conexion = ConexionBD.getConnection(); Statement st = conexion.createStatement()) {
            st.execute("DROP TABLE IF EXISTS Jugador");
            st.execute(crearTabla);
        }
    }

    static void desactivar() {
        System.clearProperty(ConexionBD.PROPIEDAD_FICHERO);
    }
}
