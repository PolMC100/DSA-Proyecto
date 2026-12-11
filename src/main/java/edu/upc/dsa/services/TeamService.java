package edu.upc.dsa.services;

import edu.upc.dsa.domain.models.Member;
import edu.upc.dsa.domain.models.Team;
import io.swagger.annotations.*;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import java.util.Arrays;

/** Minimo 2 - EJ2: consultar los miembros del equipo (ruta dummy, sin BD). */
@Api(value = "/user", description = "Equipo del usuario (minimo 2)")
@Path("/user")
@Produces(MediaType.APPLICATION_JSON)
public class TeamService {
    private static final String AVATAR = "https://cdn.pixabay.com/photo/2017/07/11/15/51/kermit-2493979_1280.png";

    @GET
    @Path("{id}/team")
    @ApiOperation(value = "Consultar los miembros del equipo de un usuario", response = Team.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Equipo del usuario")})
    public Team getTeam(@PathParam("id") String id) {
        System.out.println("GET /user/" + id + "/team -> devolviendo equipo dummy");
        return new Team("porxinos", Arrays.asList(
                new Member("Juan", AVATAR, 250),
                new Member("Palomo", AVATAR, 200)));
    }
}
