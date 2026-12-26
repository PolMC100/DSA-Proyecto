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

@Api(value = "/media", description = "Videos de ayuda del juego")
@Path("/media")
public class MediaService {

    @GET
    @ApiOperation(value = "Lista de videos de ayuda", response = Video.class, responseContainer = "List")
    @ApiResponses(value = {
            @ApiResponse(code = 200, message = "Lista de videos", response = Video.class, responseContainer = "List")
    })
    @Produces(MediaType.APPLICATION_JSON)
    public Response getMedia() {

        System.out.println("Peticion GET /media recibida");

        // Datos fijos, sin base de datos
        List<Video> videos = new LinkedList<>();
        videos.add(new Video("https://www.youtube.com/watch?v=de8F4jwTbE8", "Como registrarse y entrar al juego"));
        videos.add(new Video("https://www.youtube.com/watch?v=R4XU8yPzSx0", "Como comprar armas en la tienda"));
        videos.add(new Video("https://www.youtube.com/watch?v=AT2BFEApCZ4", "Como subir en la clasificacion"));

        GenericEntity<List<Video>> entity = new GenericEntity<List<Video>>(videos) {};
        return Response.status(200).entity(entity).build();
    }
}
