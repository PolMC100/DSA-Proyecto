package edu.upc.dsa.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import edu.upc.dsa.domain.models.Jugador;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Prueba el DAO con una BD en memoria. */
public class UsuarioDAOTest {

    private final UsuarioDAO dao = new UsuarioDAO();

    @Before
    public void activarBD() throws Exception { BDEnMemoria.activar(); }

    @After
    public void desactivarBD() { BDEnMemoria.desactivar(); }

    private static Jugador jugador(String id, String usuario) {
        Jugador j = new Jugador(id, "Nombre " + id, false);
        j.setUsuario(usuario);
        j.setPassword("hash");
        return j;
    }

    @Test
    public void guardarYBuscar() throws Exception {
        dao.guardar(jugador("J1", "pepito"));
        dao.guardar(jugador("J2", "juanito"));

        assertEquals("Nombre J1", dao.buscarPorId("J1").getNombre());
        assertEquals("J2", dao.buscarPorUsuario("juanito").getIdJugador());
        assertNull(dao.buscarPorUsuario("nadie"));
        assertEquals(2, dao.listar().size());
    }

    @Test
    public void actualizarYEliminar() throws Exception {
        Jugador j = jugador("J1", "pepito");
        dao.guardar(j);
        j.setCreditos(50);
        dao.actualizar(j);
        assertEquals(50, dao.buscarPorId("J1").getCreditos());

        dao.eliminar(j);
        assertNull(dao.buscarPorId("J1"));
    }

    @Test
    public void elUsuarioNoSePuedeRepetir() throws Exception {
        dao.guardar(jugador("J1", "pepito"));
        assertThrows(Exception.class, () -> dao.guardar(jugador("J2", "pepito")));
    }
}
