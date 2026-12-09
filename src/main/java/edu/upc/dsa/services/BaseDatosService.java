package edu.upc.dsa.services;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import edu.upc.dsa.MyExceptionMapper.ErrorEntity;
import edu.upc.dsa.db.ConexionBD;
import edu.upc.dsa.db.UsuarioDAO;
import edu.upc.dsa.db.UsuarioDAO.UsuarioBD;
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
    @ApiOperation(value = "Usuarios guardados en la tabla usuarios de MariaDB (sin contraseñas)",
            response = UsuarioBD.class, responseContainer = "List")
    @ApiResponses({@ApiResponse(code = 200, message = "Filas de la tabla usuarios"),
            @ApiResponse(code = 503, message = "La base de datos no está disponible")})
    public Response getUsuarios() {
        try (Connection conn = ConexionBD.getConnection()) {
            List<UsuarioBD> usuarios = new UsuarioDAO().listarUsuarios(conn);
            return Response.ok(new GenericEntity<List<UsuarioBD>>(usuarios) { }).build();
        } catch (IOException | SQLException e) {
            LOGGER.warn("No se puede leer la tabla usuarios: {}", e.getMessage());
            return Response.status(503).type(MediaType.APPLICATION_JSON)
                    .entity(new ErrorEntity(503, "La base de datos no está disponible")).build();
        }
    }
}
