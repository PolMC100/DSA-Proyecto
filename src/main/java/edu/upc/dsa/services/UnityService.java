package edu.upc.dsa.services;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import edu.upc.dsa.db.PartidaBD;
import edu.upc.dsa.domain.models.Partida;
import edu.upc.dsa.domain.models.ResultadoJugador;
import edu.upc.dsa.domain.repository.JuegoManager;
import edu.upc.dsa.domain.repository.JuegoManagerImpl;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;

/** Unity llama aquí al terminar una partida para guardar el resultado (issue #89). */
@Api(value = "/unity", description = "Resultado de las partidas jugadas en Unity")
@Path("unity")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UnityService {

    private static final Logger LOGGER = LogManager.getLogger(UnityService.class);
    private final JuegoManager manager = JuegoManagerImpl.getInstance();

    @POST
    @Path("resultado")
    @ApiOperation(value = "Guardar el resultado de una partida de Unity", response = ResultadoJugador.class)
    @ApiResponses({@ApiResponse(code = 201, message = "Resultado guardado"),
            @ApiResponse(code = 400, message = "Faltan datos o hay numeros negativos"),
            @ApiResponse(code = 404, message = "El jugador no existe")})
    public Response guardarResultado(ResultadoUnity datos) {
        if (datos == null || datos.getIdJugador() == null || datos.getIdJugador().isBlank()
                || datos.getBajas() < 0 || datos.getMuertes() < 0 || datos.getPuntuacion() < 0) {
            throw new IllegalArgumentException("Faltan datos o hay numeros negativos");
        }
        if (!manager.existeJugadorHumano(datos.getIdJugador())) {
            throw new NoSuchElementException("No existe el jugador " + datos.getIdJugador());
        }

        // La partida ya se ha jugado en Unity: se crea directamente como FINALIZADA
        Partida partida = new Partida(UUID.randomUUID().toString(), datos.getIdJugador());
        partida.setEstado(Partida.Estado.FINALIZADA);
        partida.setFinMillis(System.currentTimeMillis());

        ResultadoJugador resultado = new ResultadoJugador(datos.getIdJugador(), partida.getId());
        resultado.setBajas(datos.getBajas());
        resultado.setMuertes(datos.getMuertes());
        resultado.setPuntuacion(datos.getPuntuacion());
        // Misma recompensa que en el resto del juego: 10 creditos por baja + 50
        resultado.setCreditosGanados(10 * datos.getBajas() + 50);

        manager.sumarExperienciaYCreditos(datos.getIdJugador(), datos.getPuntuacion(), resultado.getCreditosGanados());

        List<ResultadoJugador> resultados = new ArrayList<>();
        resultados.add(resultado);
        PartidaBD.guardarPartida(partida, resultados);

        LOGGER.info("Resultado de Unity guardado: jugador {}, partida {}", datos.getIdJugador(), partida.getId());
        return Response.status(201).entity(resultado).build();
    }

    /** Lo que manda Unity al acabar la partida. */
    public static class ResultadoUnity {
        @ApiModelProperty(example = "id-del-jugador", required = true)
        private String idJugador;
        @ApiModelProperty(example = "3")
        private int bajas;
        @ApiModelProperty(example = "1")
        private int muertes;
        @ApiModelProperty(example = "300")
        private int puntuacion;

        public ResultadoUnity() { }

        public String getIdJugador() { return idJugador; }
        public void setIdJugador(String idJugador) { this.idJugador = idJugador; }
        public int getBajas() { return bajas; }
        public void setBajas(int bajas) { this.bajas = bajas; }
        public int getMuertes() { return muertes; }
        public void setMuertes(int muertes) { this.muertes = muertes; }
        public int getPuntuacion() { return puntuacion; }
        public void setPuntuacion(int puntuacion) { this.puntuacion = puntuacion; }
    }
}
