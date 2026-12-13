package edu.upc.dsa.db;

import edu.upc.dsa.domain.models.Jugador;
import edu.upc.dsa.orm.FactorySession;
import edu.upc.dsa.orm.Session;
import java.util.List;
import java.util.Map;

/**
 * DAO de usuarios (issue #57): guarda y lee jugadores en la tabla Jugador.
 * Aquí no hay SQL: lo genera el ORM. Todos los métodos hacen lo mismo:
 * abrir una sesión, usarla y cerrarla siempre en el finally.
 */
public class UsuarioDAO {

    public void guardar(Jugador jugador) throws Exception {
        Session session = null;
        try {
            session = FactorySession.openSession();
            session.save(jugador);
        } finally {
            if (session != null) session.close();
        }
    }

    /** Devuelve null si no existe. */
    public Jugador buscarPorId(String id) throws Exception {
        Session session = null;
        try {
            session = FactorySession.openSession();
            return session.get(Jugador.class, id);
        } finally {
            if (session != null) session.close();
        }
    }

    /** Para el login, donde se conoce el usuario pero no el id. Devuelve null si no existe. */
    public Jugador buscarPorUsuario(String usuario) throws Exception {
        Session session = null;
        try {
            session = FactorySession.openSession();
            List<Jugador> encontrados = session.findAll(Jugador.class, Map.of("usuario", usuario));
            return encontrados.isEmpty() ? null : encontrados.get(0);
        } finally {
            if (session != null) session.close();
        }
    }

    public List<Jugador> listar() throws Exception {
        Session session = null;
        try {
            session = FactorySession.openSession();
            return session.findAll(Jugador.class);
        } finally {
            if (session != null) session.close();
        }
    }

    public void actualizar(Jugador jugador) throws Exception {
        Session session = null;
        try {
            session = FactorySession.openSession();
            session.update(jugador);
        } finally {
            if (session != null) session.close();
        }
    }

    public void eliminar(Jugador jugador) throws Exception {
        Session session = null;
        try {
            session = FactorySession.openSession();
            session.delete(jugador);
        } finally {
            if (session != null) session.close();
        }
    }
}
