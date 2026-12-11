package edu.upc.dsa.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.MediaType;

import org.glassfish.grizzly.http.server.HttpServer;
import org.junit.Assume;
import org.junit.Test;

import edu.upc.dsa.Main;
import edu.upc.dsa.domain.models.Jugador;
import edu.upc.dsa.domain.models.Partida;
import edu.upc.dsa.domain.models.ResultadoJugador;
import edu.upc.dsa.domain.repository.JuegoManagerImpl;
import edu.upc.dsa.orm.FactorySession;
import edu.upc.dsa.orm.OrmException;
import edu.upc.dsa.orm.Session;

/**
 * Al terminar una partida, se guarda en MariaDB con el ORM (tablas Partida y ResultadoJugador)
 * y GET /bd/partidas la devuelve. Si no hay BD, el test de integración se salta.
 */
public class PartidaBDTest {

    @Test
    public void desactivadoNoGuardaNada() {
        String antes = System.getProperty(PartidaBD.PROPIEDAD_ACTIVO);
        System.setProperty(PartidaBD.PROPIEDAD_ACTIVO, "false");
        try {
            assertFalse(PartidaBD.guardarPartida(new Partida("x", "y"), List.of()));
        } finally {
            restaurar(antes);
        }
    }

    @Test
    public void alFinalizarLaPartidaSeGuardaEnMariaDB() {
        comprobarBdOSaltar();
        String antes = System.getProperty(PartidaBD.PROPIEDAD_ACTIVO);
        System.setProperty(PartidaBD.PROPIEDAD_ACTIVO, "true");
        AtomicLong reloj = new AtomicLong(1_000_000L);
        JuegoManagerImpl manager = new JuegoManagerImpl(reloj::get);
        String id = null;
        try {
            Jugador humano = manager.registrarJugador("orm_test", "Prueba#2026");
            id = manager.crearPartida(humano.getIdJugador(), 2).getId();
            manager.iniciarPartida(id);
            manager.registrarBaja(id, humano.getIdJugador(), "bot-1");
            reloj.addAndGet(60_000L);
            manager.finalizarPartida(id);

            List<ResultadoJugador> guardados = PartidaBD.resultadosDePartida(id);
            assertEquals(3, guardados.size()); // humano + 2 bots
            ResultadoJugador primero = guardados.get(0); // ordenados por puntuación
            assertEquals(humano.getIdJugador(), primero.getIdJugador());
            assertEquals(1, primero.getBajas());
            assertEquals(60, primero.getCreditosGanados()); // 10 * 1 baja + 50

            final String idPartida = id;
            Partida guardada = PartidaBD.listarPartidas().stream()
                    .filter(p -> p.getId().equals(idPartida)).findFirst().orElseThrow();
            assertEquals(Partida.Estado.FINALIZADA, guardada.getEstado());
            assertEquals(1_060_000L, guardada.getFinMillis());
        } finally {
            restaurar(antes);
            borrar(id);
        }
    }

    @Test
    public void getBdPartidasDevuelveLasGuardadas() throws Exception {
        comprobarBdOSaltar();
        String antes = System.getProperty(PartidaBD.PROPIEDAD_ACTIVO);
        System.setProperty(PartidaBD.PROPIEDAD_ACTIVO, "true");
        JuegoManagerImpl manager = JuegoManagerImpl.getInstance();
        manager.limpiar();
        HttpServer server = Main.startServer(URI.create("http://localhost:0/dsaApp/"));
        Client client = ClientBuilder.newClient();
        String id = null;
        try {
            Jugador humano = manager.registrarJugador("orm_api", "Prueba#2026");
            id = manager.crearPartida(humano.getIdJugador(), 1).getId();
            manager.iniciarPartida(id);
            manager.finalizarPartida(id);

            int port = server.getListeners().iterator().next().getPort();
            String base = "http://localhost:" + port + "/dsaApp/bd/";
            List<Partida> partidas = client.target(base + "partidas").request(MediaType.APPLICATION_JSON)
                    .get(new GenericType<List<Partida>>() { });
            final String idPartida = id;
            assertTrue(partidas.stream().anyMatch(p -> idPartida.equals(p.getId())));

            List<ResultadoJugador> resultados = client.target(base + "partidas/" + id + "/resultados")
                    .request(MediaType.APPLICATION_JSON).get(new GenericType<List<ResultadoJugador>>() { });
            assertEquals(2, resultados.size());
        } finally {
            client.close();
            Main.stopServer(server);
            manager.limpiar();
            restaurar(antes);
            borrar(id);
        }
    }

    private static void comprobarBdOSaltar() {
        try (Session session = FactorySession.openSession()) {
            session.findAll(Partida.class);
        } catch (OrmException e) {
            Assume.assumeNoException("Sin acceso a la BD, se salta el test: " + e.getMessage(), e);
        }
    }

    private static void borrar(String id) {
        if (id == null) return;
        try (Session session = FactorySession.openSession()) {
            session.delete(new Partida(id, "x")); // ON DELETE CASCADE borra sus resultados
        }
    }

    private static void restaurar(String valor) {
        if (valor == null) System.clearProperty(PartidaBD.PROPIEDAD_ACTIVO);
        else System.setProperty(PartidaBD.PROPIEDAD_ACTIVO, valor);
    }
}
