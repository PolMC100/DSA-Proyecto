package edu.upc.dsa.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.UUID;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.glassfish.grizzly.http.server.HttpServer;
import org.junit.Assume;
import org.junit.Test;

import edu.upc.dsa.Main;
import edu.upc.dsa.db.UsuarioDAO.UsuarioBD;
import edu.upc.dsa.domain.repository.JuegoManagerImpl;
import edu.upc.dsa.services.JuegoService.Credenciales;
import edu.upc.dsa.services.JuegoService.Perfil;

/**
 * El registro por la API guarda el usuario en MariaDB y GET /bd/usuarios lo devuelve.
 * Si no hay BD, el test de integración se salta (como UsuarioDAOTest).
 */
public class RegistroBDTest {

    @Test
    public void laContrasenaSeGuardaComoHashYNoEnClaro() {
        String hash = RegistroBD.hashPassword("Secreta#1");
        assertFalse(hash.contains("Secreta#1"));
        assertTrue(hash.startsWith("pbkdf2$"));
        assertNotEquals(hash, RegistroBD.hashPassword("Secreta#1")); // cada hash lleva su propia sal
        assertTrue(RegistroBD.comprobarPassword("Secreta#1", hash));
        assertFalse(RegistroBD.comprobarPassword("otra#clave", hash));
    }

    @Test
    public void sinBdElRegistroNoFalla() {
        String antes = System.getProperty(RegistroBD.PROPIEDAD_ACTIVO);
        System.setProperty(RegistroBD.PROPIEDAD_ACTIVO, "false");
        try {
            assertFalse(RegistroBD.guardarJugador(UUID.randomUUID().toString(), "x", "Secreta#1"));
        } finally {
            restaurar(antes);
        }
    }

    @Test
    public void registrarPorLaApiGuardaLaFilaEnMariaDB() throws Exception {
        try (Connection conn = conectarOSaltar()) {
            String antes = System.getProperty(RegistroBD.PROPIEDAD_ACTIVO);
            System.setProperty(RegistroBD.PROPIEDAD_ACTIVO, "true");
            JuegoManagerImpl.getInstance().limpiar();
            HttpServer server = Main.startServer(URI.create("http://localhost:0/dsaApp/"));
            Client client = ClientBuilder.newClient();
            String usuario = "test_bd_" + UUID.randomUUID().toString().substring(0, 8);
            String id = null;
            try {
                int port = server.getListeners().iterator().next().getPort();
                String base = "http://localhost:" + port + "/dsaApp/";

                Credenciales datos = new Credenciales();
                datos.setUsuario(usuario);
                datos.setPassword("Prueba#2026");
                try (Response r = client.target(base + "auth/register").request(MediaType.APPLICATION_JSON)
                        .post(Entity.json(datos))) {
                    assertEquals(201, r.getStatus());
                    id = r.readEntity(Perfil.class).getId();
                }

                // La fila está en MariaDB, con el mismo id y sin la contraseña en claro.
                try (PreparedStatement ps = conn.prepareStatement("SELECT nombre, password FROM usuarios WHERE id = ?")) {
                    ps.setString(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        assertTrue(rs.next());
                        assertEquals(usuario, rs.getString("nombre"));
                        assertTrue(RegistroBD.comprobarPassword("Prueba#2026", rs.getString("password")));
                    }
                }

                // Y GET /bd/usuarios la devuelve.
                List<UsuarioBD> lista = client.target(base + "bd/usuarios").request(MediaType.APPLICATION_JSON)
                        .get(new GenericType<List<UsuarioBD>>() { });
                final String idCreado = id;
                assertTrue(lista.stream().anyMatch(u -> idCreado.equals(u.getId()) && usuario.equals(u.getNombre())));

                // Cambiar el nombre con PUT /jugadores/{id} también cambia la fila.
                String nuevo = usuario + "_v2";
                try (Response r = client.target(base + "jugadores/" + id).request(MediaType.APPLICATION_JSON)
                        .put(Entity.json("{\"nombre\":\"" + nuevo + "\"}"))) {
                    assertEquals(200, r.getStatus());
                }
                assertEquals(nuevo, nombreEnBd(conn, id));

                // Y DELETE /jugadores/{id} la borra.
                try (Response r = client.target(base + "jugadores/" + id).request().delete()) {
                    assertEquals(204, r.getStatus());
                }
                assertEquals(null, nombreEnBd(conn, id));
            } finally {
                client.close();
                Main.stopServer(server);
                JuegoManagerImpl.getInstance().limpiar();
                restaurar(antes);
                if (id != null) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM usuarios WHERE id = ?")) {
                        ps.setString(1, id);
                        ps.executeUpdate();
                    }
                }
            }
        }
    }

    private static Connection conectarOSaltar() {
        try {
            return ConexionBD.getConnection();
        } catch (Exception e) {
            Assume.assumeNoException("Sin acceso a la BD, se salta el test: " + e.getMessage(), e);
            return null;
        }
    }

    private static String nombreEnBd(Connection conn, String id) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT nombre FROM usuarios WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("nombre") : null;
            }
        }
    }

    private static void restaurar(String valor) {
        if (valor == null) System.clearProperty(RegistroBD.PROPIEDAD_ACTIVO);
        else System.setProperty(RegistroBD.PROPIEDAD_ACTIVO, valor);
    }
}
