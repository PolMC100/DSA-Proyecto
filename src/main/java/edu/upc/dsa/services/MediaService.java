package edu.upc.dsa.services;

import edu.upc.dsa.domain.models.Video;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.LinkedList;
import java.util.List;

@Api(value = "/media", description = "Endpoint to Media Service")
@Path("/media")
public class MediaService {

    @GET
    @ApiOperation(value = "get all support videos", notes = "ruta dummy del minimo 2")
    @ApiResponses(value = {
            @ApiResponse(code = 200, message = "Successful", response = Video.class, responseContainer = "List")
    })
    @Path("/")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getMedia() {

        System.out.println("Peticion GET /media recibida");

        // Dades fixes (dummy), sense base de dades
        List<Video> videos = new LinkedList<>();
        videos.add(new Video("https://www.youtube.com/watch?v=de8F4jwTbE8", "Aquest video mostra com registrarse, i com entrar al joc:"));
        videos.add(new Video("https://www.youtube.com/watch?v=R4XU8yPzSx0", "Aquest video mostra com comprar armes a la botiga:"));
        videos.add(new Video("https://www.youtube.com/watch?v=AT2BFEApCZ4", "Aquest video mostra com pujar a la classificació:"));

        GenericEntity<List<Video>> entity = new GenericEntity<List<Video>>(videos) {};
        // 200 = OK, és un GET que només llegeix (201 seria per crear, amb POST)
        return Response.status(200).entity(entity).build();
    }
}
