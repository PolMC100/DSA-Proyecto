package edu.upc.dsa.orm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import edu.upc.dsa.db.BDEnMemoria;
import edu.upc.dsa.domain.models.Partida;
import edu.upc.dsa.domain.models.ResultadoJugador;

/**
 * Prueba del ORM con las tablas Partida y ResultadoJugador de sql/schema.sql.
 * Usa una BD en memoria, así que no hace falta MariaDB.
 */
public class SessionImplTest {

    private Session session;
    private String id;

    @Before
    public void abrir() throws Exception {
        BDEnMemoria.activar();
        session = FactorySession.openSession();
        id = UUID.randomUUID().toString();
    }

    @After
    public void cerrar() throws Exception {
        session.close();
        BDEnMemoria.desactivar();
    }

    @Test
    public void guardarYLeerUnaPartidaSinEscribirSql() throws Exception {
        Partida p = new Partida(id, "jugador-1");
        p.setEstado(Partida.Estado.FINALIZADA);
        p.setInicioMillis(1_000L);
        p.setFinMillis(301_000L);
        session.save(p);

        Partida leida = session.get(Partida.class, id);
        assertEquals(id, leida.getId());
        assertEquals("jugador-1", leida.getIdJugadorHumano());
        assertEquals(Partida.Estado.FINALIZADA, leida.getEstado()); // el enum se guarda como texto
        assertEquals(301_000L, leida.getFinMillis());
    }

    @Test
    public void actualizarYBorrar() throws Exception {
        Partida p = new Partida(id, "jugador-1");
        session.save(p);
        p.setEstado(Partida.Estado.EN_CURSO);
        p.setInicioMillis(5_000L);
        session.update(p);
        assertEquals(Partida.Estado.EN_CURSO, session.get(Partida.class, id).getEstado());
        assertEquals(5_000L, session.get(Partida.class, id).getInicioMillis());

        session.delete(p);
        assertNull(session.get(Partida.class, id));
    }

    @Test
    public void findAllConCondiciones() throws Exception {
        session.save(new Partida(id, "jugador-1"));
        ResultadoJugador humano = new ResultadoJugador("jugador-1", id);
        humano.setBajas(2);
        humano.setPuntuacion(200);
        session.save(humano);
        session.save(new ResultadoJugador("bot-1", id));

        List<ResultadoJugador> resultados = session.findAll(ResultadoJugador.class, Map.of("idPartida", id));
        assertEquals(2, resultados.size());
        assertTrue(resultados.stream().anyMatch(r -> r.getIdJugador().equals("jugador-1") && r.getBajas() == 2));
        assertTrue(session.findAll(Partida.class).stream().anyMatch(p -> p.getId().equals(id)));
    }

    @Test(expected = SQLException.class)
    public void guardarDosVecesElMismoIdDaError() throws Exception {
        session.save(new Partida(id, "jugador-1"));
        session.save(new Partida(id, "jugador-1")); // clave primaria repetida
    }
}
