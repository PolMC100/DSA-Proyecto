package edu.upc.dsa.orm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import edu.upc.dsa.domain.models.Jugador;
import edu.upc.dsa.domain.models.Partida;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Prueba la Session con H2, una BD en memoria: no hace falta tener MariaDB instalado. */
public class SessionTest {

    private Connection conexion;
    private Session session;

    @Before
    public void crearTablas() throws Exception {
        conexion = DriverManager.getConnection("jdbc:h2:mem:;MODE=MariaDB");
        try (Statement st = conexion.createStatement()) {
            st.execute("CREATE TABLE Jugador (idJugador VARCHAR(64) PRIMARY KEY, nombre VARCHAR(64),"
                    + " usuario VARCHAR(64), password VARCHAR(64), bot BOOLEAN, vida INT,"
                    + " experiencia INT, nivel INT, creditos INT)");
            st.execute("CREATE TABLE Partida (id VARCHAR(64) PRIMARY KEY, idJugadorHumano VARCHAR(64),"
                    + " estado VARCHAR(16), inicioMillis BIGINT, finMillis BIGINT)");
        }
        session = new SessionImpl(conexion);
    }

    @After
    public void cerrar() throws Exception {
        session.close();
    }

    @Test
    public void guardarYLeer() throws Exception {
        Jugador j = new Jugador("J1", "Pepito", true);
        j.setCreditos(120);
        session.save(j);

        Jugador leido = session.get(Jugador.class, "J1");
        assertEquals("Pepito", leido.getNombre());
        assertNull(leido.getUsuario());
        assertTrue(leido.isBot());
        assertEquals(100, leido.getVida());
        assertEquals(120, leido.getCreditos());
        assertNull(session.get(Jugador.class, "no existe"));
    }

    /** Se modifica solo el jugador indicado, no los demás. */
    @Test
    public void modificar() throws Exception {
        Jugador j = new Jugador("J1", "Pepito", false);
        session.save(j);
        session.save(new Jugador("J2", "Juanito", false));
        j.setNombre("Pepe");
        j.setCreditos(999);
        session.update(j);

        assertEquals("Pepe", session.get(Jugador.class, "J1").getNombre());
        assertEquals(999, session.get(Jugador.class, "J1").getCreditos());
        assertEquals("Juanito", session.get(Jugador.class, "J2").getNombre());
    }

    @Test
    public void borrarYListar() throws Exception {
        Jugador j = new Jugador("J1", "Pepito", false);
        session.save(j);
        session.save(new Jugador("J2", "Juanito", false));
        assertEquals(2, session.findAll(Jugador.class).size());

        session.delete(j);
        assertEquals(1, session.findAll(Jugador.class).size());
        assertEquals("J2", session.findAll(Jugador.class).get(0).getIdJugador());
    }

    @Test
    public void buscarConCondiciones() throws Exception {
        session.save(new Jugador("J1", "Pepito", false));
        session.save(new Jugador("J2", "Juanito", false));
        assertEquals("J2", session.findAll(Jugador.class, Map.of("nombre", "Juanito")).get(0).getIdJugador());
        assertTrue(session.findAll(Jugador.class, Map.of("nombre", "Juanito", "nivel", 7)).isEmpty());
    }

    /** El mismo ORM sirve para otra clase sin cambiar nada. */
    @Test
    public void funcionaConOtraClase() throws Exception {
        Partida p = new Partida("P1", "J1");
        p.setEstado(Partida.Estado.EN_CURSO);
        p.setInicioMillis(1_700_000_000_000L);
        session.save(p);

        Partida leida = session.get(Partida.class, "P1");
        assertEquals(Partida.Estado.EN_CURSO, leida.getEstado());
        assertEquals(1_700_000_000_000L, leida.getInicioMillis());
    }

    /** Como en la foto del profe: el texto se guarda tal cual y la tabla sigue ahí. */
    @Test
    public void sinInyeccionSql() throws Exception {
        String malo = "McDonald's'; DROP TABLE Jugador; --";
        session.save(new Jugador("J1", malo, false));
        assertEquals(malo, session.get(Jugador.class, "J1").getNombre());
    }

    @Test
    public void closeCierraLaConexion() throws Exception {
        session.close();
        assertTrue(conexion.isClosed());
    }
}
