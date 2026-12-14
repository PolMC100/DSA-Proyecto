package edu.upc.dsa.services;

import java.util.List;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import edu.upc.dsa.MyExceptionMapper.ErrorEntity;
import edu.upc.dsa.db.PartidaBD;
import edu.upc.dsa.db.UsuarioDAO;
import edu.upc.dsa.domain.models.Partida;
import edu.upc.dsa.domain.models.ResultadoJugador;
import edu.upc.dsa.services.JuegoService.Perfil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;

/** Consultas de solo lectura a MariaDB, para comprobar lo que hay guardado (issue #50). */
@Api(value = "/bd", description = "Base de datos MariaDB (solo lectura)")
@Path("bd")
@Produces(MediaType.APPLICATION_JSON)
public class BaseDatosService {

    private static final Logger LOGGER = LogManager.getLogger(BaseDatosService.class);

    @GET
    @Path("usuarios")
    @ApiOperation(value = "Usuarios guardados en la tabla Jugador de MariaDB (sin contraseñas)",
            response = Perfil.class, responseContainer = "List")
    @ApiResponses({@ApiResponse(code = 200, message = "Filas de la tabla Jugador"),
            @ApiResponse(code = 503, message = "La base de datos no está disponible")})
    public Response getUsuarios() {
        try {
            List<Perfil> usuarios = new UsuarioDAO().listar().stream().map(Perfil::from).toList();
            return Response.ok(new GenericEntity<List<Perfil>>(usuarios) { }).build();
        } catch (Exception e) {
            LOGGER.warn("No se puede leer la tabla Jugador: {}", e.getMessage());
            return Response.status(503).type(MediaType.APPLICATION_JSON)
                    .entity(new ErrorEntity(503, "La base de datos no está disponible")).build();
        }
    }

    @GET
    @Path("partidas")
    @ApiOperation(value = "Partidas terminadas guardadas en MariaDB con el ORM (la más reciente primero)",
            response = Partida.class, responseContainer = "List")
    @ApiResponses({@ApiResponse(code = 200, message = "Filas de la tabla Partida"),
            @ApiResponse(code = 503, message = "La base de datos no está disponible")})
    public Response getPartidas() {
        try {
            List<Partida> partidas = PartidaBD.listarPartidas();
            return Response.ok(new GenericEntity<List<Partida>>(partidas) { }).build();
        } catch (Exception e) {
            return bdNoDisponible("Partida", e);
        }
    }

    @GET
    @Path("partidas/{id}/resultados")
    @ApiOperation(value = "Marcador guardado de una partida terminada",
            response = ResultadoJugador.class, responseContainer = "List")
    @ApiResponses({@ApiResponse(code = 200, message = "Filas de ResultadoJugador de esa partida (lista vacía si no existe)"),
            @ApiResponse(code = 503, message = "La base de datos no está disponible")})
    public Response getResultadosPartida(@PathParam("id") String id) {
        try {
            List<ResultadoJugador> resultados = PartidaBD.resultadosDePartida(id);
            return Response.ok(new GenericEntity<List<ResultadoJugador>>(resultados) { }).build();
        } catch (Exception e) {
            return bdNoDisponible("ResultadoJugador", e);
        }
    }

    private static Response bdNoDisponible(String tabla, Exception e) {
        LOGGER.warn("No se puede leer la tabla {}: {}", tabla, e.getMessage());
        return Response.status(503).type(MediaType.APPLICATION_JSON)
                .entity(new ErrorEntity(503, "La base de datos no está disponible")).build();
    }
}
