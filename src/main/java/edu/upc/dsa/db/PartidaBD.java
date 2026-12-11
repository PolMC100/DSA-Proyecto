package edu.upc.dsa.db;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import edu.upc.dsa.domain.models.Partida;
import edu.upc.dsa.domain.models.ResultadoJugador;
import edu.upc.dsa.orm.FactorySession;
import edu.upc.dsa.orm.OrmException;
import edu.upc.dsa.orm.Session;

/**
 * DAO de partidas: guarda en MariaDB las partidas que terminan y su marcador, USANDO EL ORM.
 *
 * Aquí no hay ni una línea de SQL: {@code session.save(partida)} genera el INSERT por reflexión
 * (tabla Partida, una columna por atributo) y {@code session.findAll(...)} genera los SELECT.
 *
 * Igual que {@link RegistroBD}, es "best effort": si no hay BD o falla, se escribe un aviso
 * en el log y el juego sigue funcionando en memoria. Se desactiva con -Ddsa.bd.partidas=false
 * (Maven lo hace en los tests para no llenar la BD de partidas de prueba).
 */
public final class PartidaBD {

    private static final Logger LOGGER = LogManager.getLogger(PartidaBD.class);

    public static final String PROPIEDAD_ACTIVO = "dsa.bd.partidas";

    private PartidaBD() { }

    public static boolean activo() {
        return Boolean.parseBoolean(System.getProperty(PROPIEDAD_ACTIVO, "true"));
    }

    /**
     * Guarda la partida terminada y una fila de resultado por participante (humanos y bots).
     * @return true si se ha guardado; false si está desactivado o la BD no responde (nunca lanza excepción).
     */
    public static boolean guardarPartida(Partida partida, List<ResultadoJugador> resultados) {
        if (!activo()) return false;
        try (Session session = FactorySession.openSession()) {
            session.save(partida);
            for (ResultadoJugador resultado : resultados) {
                session.save(resultado);
            }
            LOGGER.info("Partida {} guardada en MariaDB con {} resultados", partida.getId(), resultados.size());
            return true;
        } catch (OrmException e) {
            LOGGER.warn("No se ha guardado la partida {} en la BD (sigue en memoria): {}",
                    partida.getId(), e.getMessage());
            return false;
        }
    }

    /** Todas las partidas guardadas, de la más reciente a la más antigua. Lanza OrmException si no hay BD. */
    public static List<Partida> listarPartidas() {
        try (Session session = FactorySession.openSession()) {
            List<Partida> partidas = session.findAll(Partida.class);
            partidas.sort(Comparator.comparingLong(Partida::getFinMillis).reversed());
            return partidas;
        }
    }

    /** Marcador guardado de una partida, ordenado por puntuación. Lanza OrmException si no hay BD. */
    public static List<ResultadoJugador> resultadosDePartida(String idPartida) {
        try (Session session = FactorySession.openSession()) {
            List<ResultadoJugador> resultados = session.findAll(ResultadoJugador.class, Map.of("idPartida", idPartida));
            resultados.sort(Comparator.comparingInt(ResultadoJugador::getPuntuacion).reversed());
            return resultados;
        }
    }
}
