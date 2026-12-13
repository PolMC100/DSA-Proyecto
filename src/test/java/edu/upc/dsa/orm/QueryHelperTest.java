package edu.upc.dsa.orm;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;

import org.junit.Test;

import edu.upc.dsa.domain.models.Jugador;

public class QueryHelperTest {

    /** Clase de ejemplo como la de las transparencias del profesor. */
    @SuppressWarnings("unused")
    static class Usuario {
        public static final String CONSTANTE = "no es columna";
        private String id;
        private String nombre;
        private String email;
        private int edad;
        private transient String temporal;
        private java.util.List<String> amigos; // no es un tipo simple: se ignora
    }

    @Test
    public void columnasEnOrdenSinStaticTransientNiListas() {
        assertEquals(Arrays.asList("id", "nombre", "email", "edad"), QueryHelper.getColumnas(Usuario.class));
        assertEquals("id", QueryHelper.getClavePrimaria(Usuario.class));
    }

    @Test
    public void insert() {
        assertEquals("INSERT INTO Usuario (id, nombre, email, edad) VALUES (?, ?, ?, ?)",
                QueryHelper.createQueryINSERT(new Usuario()));
    }

    @Test
    public void selectPorId() {
        assertEquals("SELECT * FROM Usuario WHERE id = ?", QueryHelper.createQuerySELECT(Usuario.class));
    }

    @Test
    public void selectTodos() {
        assertEquals("SELECT * FROM Usuario", QueryHelper.createQuerySELECTAll(Usuario.class));
    }

    @Test
    public void updateDejaElIdAlFinal() {
        assertEquals("UPDATE Usuario SET nombre = ?, email = ?, edad = ? WHERE id = ?",
                QueryHelper.createQueryUPDATE(new Usuario()));
    }

    @Test
    public void delete() {
        assertEquals("DELETE FROM Usuario WHERE id = ?", QueryHelper.createQueryDELETE(Usuario.class));
    }

    @Test
    public void funcionaConUnaClaseRealDelJuego() {
        // Jugador tiene un Inventario (objeto) que no se guarda en esta tabla.
        assertEquals("INSERT INTO Jugador (idJugador, nombre, usuario, password, bot, vida, experiencia, nivel, creditos)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                QueryHelper.createQueryINSERT(new Jugador()));
        assertEquals("DELETE FROM Jugador WHERE idJugador = ?", QueryHelper.createQueryDELETE(Jugador.class));
    }

    @Test(expected = IllegalArgumentException.class)
    public void claseSinAtributosFalla() {
        QueryHelper.createQueryINSERT(new Object());
    }

    @Test
    public void selectConCondicionesUnidasConAnd() {
        assertEquals("SELECT * FROM Usuario WHERE nombre = ? AND edad = ?",
                QueryHelper.createQuerySELECTWhere(Usuario.class, Arrays.asList("nombre", "edad")));
        assertEquals("SELECT * FROM Usuario", QueryHelper.createQuerySELECTWhere(Usuario.class, java.util.List.of()));
    }

    @Test(expected = IllegalArgumentException.class)
    public void selectConUnaColumnaQueNoEsAtributoSeRechaza() {
        // Un nombre de columna inventado (o con SQL dentro) nunca llega a la sentencia.
        QueryHelper.createQuerySELECTWhere(Usuario.class, Arrays.asList("nombre; DROP TABLE Usuario"));
    }
}
