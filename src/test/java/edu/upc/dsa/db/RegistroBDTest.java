package edu.upc.dsa.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import edu.upc.dsa.Main;
import edu.upc.dsa.domain.models.Jugador;
import edu.upc.dsa.domain.repository.JuegoManagerImpl;
import edu.upc.dsa.services.JuegoService.Credenciales;
import edu.upc.dsa.services.JuegoService.Perfil;
import java.net.URI;
import java.util.List;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import org.glassfish.grizzly.http.server.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Registro y login por la API contra la BD (en memoria, sin MariaDB). */
public class RegistroBDTest {

    private static final String PASSWORD = "Prueba#2026";

    private String activoAntes;
    private HttpServer server;
    private Client client;
    private String base;

    @Before
    public void arrancar() throws Exception {
        activoAntes = System.getProperty(RegistroBD.PROPIEDAD_ACTIVO);
        System.setProperty(RegistroBD.PROPIEDAD_ACTIVO, "true");
        BDEnMemoria.activar();
        JuegoManagerImpl.getInstance().limpiar();
        server = Main.startServer(URI.create("http://localhost:0/dsaApp/"));
        client = ClientBuilder.newClient();
        base = "http://localhost:" + server.getListeners().iterator().next().getPort() + "/dsaApp/";
    }

    @After
    public void parar() {
        client.close();
        Main.stopServer(server);
        JuegoManagerImpl.getInstance().limpiar();
        BDEnMemoria.desactivar();
        if (activoAntes == null) System.clearProperty(RegistroBD.PROPIEDAD_ACTIVO);
        else System.setProperty(RegistroBD.PROPIEDAD_ACTIVO, activoAntes);
    }

    private Response enviar(String ruta, String usuario, String password) {
        Credenciales datos = new Credenciales();
        datos.setUsuario(usuario);
        datos.setPassword(password);
        return client.target(base + ruta).request(MediaType.APPLICATION_JSON).post(Entity.json(datos));
    }

    private int estado(String ruta, String usuario, String password) {
        try (Response r = enviar(ruta, usuario, password)) { return r.getStatus(); }
    }

    private String registrar(String usuario) {
        try (Response r = enviar("auth/register", usuario, PASSWORD)) {
            assertEquals(201, r.getStatus());
            return r.readEntity(Perfil.class).getId();
        }
    }

    /** Al reiniciar el servidor se pierde la memoria, pero no la BD. */
    private static void reiniciar() { JuegoManagerImpl.getInstance().limpiar(); }

    @Test
    public void registrarGuardaElJugadorConLaContrasenaCifrada() throws Exception {
        String id = registrar("Pepito");
        Jugador guardado = new UsuarioDAO().buscarPorUsuario("pepito");
        assertEquals(id, guardado.getIdJugador());
        assertEquals("Pepito", guardado.getNombre());
        assertTrue(RegistroBD.comprobarPassword(PASSWORD, guardado.getPassword()));

        List<Perfil> lista = client.target(base + "bd/usuarios").request(MediaType.APPLICATION_JSON)
                .get(new GenericType<List<Perfil>>() { });
        assertEquals(1, lista.size());
        assertEquals(id, lista.get(0).getId());
    }

    @Test
    public void loginDespuesDeReiniciar() {
        String id = registrar("Pepito");
        reiniciar();

        assertEquals(401, estado("auth/login", "Pepito", "Otra#clave1"));
        assertEquals(401, estado("auth/login", "nadie", PASSWORD));
        try (Response r = enviar("auth/login", "Pepito", PASSWORD)) {
            assertEquals(200, r.getStatus());
            assertEquals(id, r.readEntity(Perfil.class).getId());
        }
        // Ya vuelve a estar en memoria, así que puede usar el resto de la API.
        assertEquals("Pepito", client.target(base + "jugadores/" + id).request().get(Perfil.class).getNombre());
    }

    @Test
    public void noSeRepiteElUsuarioDespuesDeReiniciar() {
        registrar("Pepito");
        reiniciar();
        assertEquals(409, estado("auth/register", "PEPITO", PASSWORD));
    }

    @Test
    public void modificarYBorrarTambienEnLaBD() throws Exception {
        String id = registrar("Pepito");
        try (Response r = client.target(base + "jugadores/" + id).request(MediaType.APPLICATION_JSON)
                .put(Entity.json("{\"nombre\":\"Pepe\",\"password\":\"Nueva#2026\"}"))) {
            assertEquals(200, r.getStatus());
        }
        assertEquals("Pepe", new UsuarioDAO().buscarPorId(id).getNombre());
        reiniciar();
        assertEquals(401, estado("auth/login", "Pepito", PASSWORD));
        assertEquals(200, estado("auth/login", "Pepito", "Nueva#2026"));

        try (Response r = client.target(base + "jugadores/" + id).request().delete()) {
            assertEquals(204, r.getStatus());
        }
        assertNull(new UsuarioDAO().buscarPorId(id));
        assertEquals(401, estado("auth/login", "Pepito", "Nueva#2026"));
    }

    @Test
    public void sinBDFuncionaEnMemoria() {
        System.setProperty(ConexionBD.PROPIEDAD_FICHERO, "/no-existe.properties");
        registrar("Pepito");
        assertEquals(200, estado("auth/login", "Pepito", PASSWORD));
        assertEquals(409, estado("auth/register", "Pepito", PASSWORD));
    }

    @Test
    public void laContrasenaSeGuardaComoHashYNoEnClaro() {
        String hash = RegistroBD.hashPassword("Secreta#1");
        assertFalse(hash.contains("Secreta#1"));
        assertTrue(hash.startsWith("pbkdf2$"));
        assertNotEquals(hash, RegistroBD.hashPassword("Secreta#1")); // cada hash lleva su propia sal
        assertTrue(RegistroBD.comprobarPassword("Secreta#1", hash));
        assertFalse(RegistroBD.comprobarPassword("otra#clave", hash));
    }
}
