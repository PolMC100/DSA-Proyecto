package edu.upc.dsa.orm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import edu.upc.dsa.domain.models.Partida;
import edu.upc.dsa.domain.models.ResultadoJugador;

/**
 * Prueba del ORM contra MariaDB con las tablas Partida y ResultadoJugador de sql/schema.sql.
 * Si no hay db.properties o la BD no responde, los tests se saltan (no fallan).
 */
public class SessionImplTest {

    private Session session;
    private String id;

    @Before
    public void abrir() {
        try {
            session = FactorySession.openSession();
        } catch (OrmException e) {
            Assume.assumeNoException("Sin acceso a la BD, se salta el test: " + e.getMessage(), e);
        }
        id = UUID.randomUUID().toString();
    }

    @After
    public void cerrar() {
        if (session == null) return;
        Partida p = new Partida(id, "x");
        session.delete(p); // ON DELETE CASCADE borra también sus resultados
        session.close();
    }

    @Test
    public void guardarYLeerUnaPartidaSinEscribirSql() {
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
    public void actualizarYBorrar() {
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
    public void findAllConCondiciones() {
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

    @Test(expected = OrmException.class)
    public void guardarDosVecesElMismoIdDaError() {
        session.save(new Partida(id, "jugador-1"));
        session.save(new Partida(id, "jugador-1")); // clave primaria repetida
    }
}
