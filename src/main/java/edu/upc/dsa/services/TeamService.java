package edu.upc.dsa.services;

import edu.upc.dsa.domain.models.Member;
import edu.upc.dsa.domain.models.Team;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.LinkedList;
import java.util.List;

@Api(value = "/user", description = "Endpoint to Team Service")
@Path("/user")
public class TeamService {

    @GET
    @ApiOperation(value = "get the team of a user", notes = "ruta dummy del minimo 2")
    @ApiResponses(value = {
            @ApiResponse(code = 200, message = "Successful", response = Team.class)
    })
    @Path("/{id}/team")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getTeam(@PathParam("id") String id) {

        System.out.println("Peticion GET /user/" + id + "/team recibida");

        String avatar = "https://cdn.pixabay.com/photo/2017/07/11/15/51/kermit-2493979_1280.png";

        List<Member> members = new LinkedList<>();
        members.add(new Member("Juan", avatar, 250));
        members.add(new Member("Palomo", avatar, 200));

        Team team = new Team("porxinos", members);
        return Response.status(200).entity(team).build();
    }
}
