package edu.upc.dsa;

import static org.junit.Assert.assertEquals;

import java.net.URI;
import java.util.List;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.Response;

import org.glassfish.grizzly.http.server.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import edu.upc.dsa.domain.models.Video;

/** GET /media devuelve los 3 videos de ayuda (issue #88). */
public class MediaServiceTest {

    private HttpServer server;
    private Client client;
    private WebTarget target;

    @Before
    public void setUp() throws Exception {
        server = Main.startServer(URI.create("http://localhost:0/dsaApp/"));
        int port = server.getListeners().iterator().next().getPort();
        client = ClientBuilder.newClient();
        target = client.target("http://localhost:" + port + "/dsaApp/");
    }

    @After
    public void tearDown() {
        client.close();
        Main.stopServer(server);
    }

    @Test
    public void getMediaDevuelveLosVideos() {
        Response response = target.path("media").request().get();
        assertEquals(200, response.getStatus());
        List<Video> videos = response.readEntity(new GenericType<List<Video>>() { });
        assertEquals(3, videos.size());
        assertEquals("Como registrarse y entrar al juego", videos.get(0).getDescription());
    }
}
