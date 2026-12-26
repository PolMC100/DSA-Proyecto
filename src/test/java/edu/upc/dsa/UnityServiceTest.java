package edu.upc.dsa;

import static org.junit.Assert.assertEquals;

import java.net.URI;
import java.util.List;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;

import org.glassfish.grizzly.http.server.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import edu.upc.dsa.db.BDEnMemoria;
import edu.upc.dsa.db.PartidaBD;
import edu.upc.dsa.domain.models.Jugador;
import edu.upc.dsa.domain.models.ResultadoJugador;
import edu.upc.dsa.domain.repository.JuegoManagerImpl;
import edu.upc.dsa.services.UnityService.ResultadoUnity;

/** POST /unity/resultado guarda la partida de Unity con el ORM (issue #89). */
public class UnityServiceTest {

    private HttpServer server;
    private Client client;
    private WebTarget target;
    private String antes;

    @Before
    public void setUp() throws Exception {
        BDEnMemoria.activar();
        antes = System.getProperty(PartidaBD.PROPIEDAD_ACTIVO);
        System.setProperty(PartidaBD.PROPIEDAD_ACTIVO, "true");
        JuegoManagerImpl.getInstance().limpiar();
        server = Main.startServer(URI.create("http://localhost:0/dsaApp/"));
        int port = server.getListeners().iterator().next().getPort();
        client = ClientBuilder.newClient();
        target = client.target("http://localhost:" + port + "/dsaApp/");
    }

    @After
    public void tearDown() {
        client.close();
        Main.stopServer(server);
        JuegoManagerImpl.getInstance().limpiar();
        if (antes == null) System.clearProperty(PartidaBD.PROPIEDAD_ACTIVO);
        else System.setProperty(PartidaBD.PROPIEDAD_ACTIVO, antes);
        BDEnMemoria.desactivar();
    }

    private ResultadoUnity datos(String idJugador, int bajas, int muertes, int puntuacion) {
        ResultadoUnity d = new ResultadoUnity();
        d.setIdJugador(idJugador);
        d.setBajas(bajas);
        d.setMuertes(muertes);
        d.setPuntuacion(puntuacion);
        return d;
    }

    @Test
    public void guardaElResultadoYDaCreditos() throws Exception {
        Jugador jugador = JuegoManagerImpl.getInstance().registrarJugador("unity_test", "Prueba#2026");
        int creditosAntes = jugador.getCreditos();

        Response response = target.path("unity/resultado").request().post(Entity.json(datos(jugador.getIdJugador(), 3, 1, 300)));
        assertEquals(201, response.getStatus());
        ResultadoJugador resultado = response.readEntity(ResultadoJugador.class);
        assertEquals(80, resultado.getCreditosGanados()); // 10 * 3 bajas + 50

        assertEquals(creditosAntes + 80, JuegoManagerImpl.getInstance().getCreditos(jugador.getIdJugador()));
        List<ResultadoJugador> guardados = PartidaBD.resultadosDePartida(resultado.getIdPartida());
        assertEquals(1, guardados.size());
        assertEquals(3, guardados.get(0).getBajas());
    }

    @Test
    public void jugadorQueNoExisteDa404() {
        Response response = target.path("unity/resultado").request().post(Entity.json(datos("no-existe", 1, 0, 10)));
        assertEquals(404, response.getStatus());
    }

    @Test
    public void numerosNegativosDan400() {
        Jugador jugador = JuegoManagerImpl.getInstance().registrarJugador("unity_test2", "Prueba#2026");
        Response response = target.path("unity/resultado").request().post(Entity.json(datos(jugador.getIdJugador(), -1, 0, 10)));
        assertEquals(400, response.getStatus());
    }
}
