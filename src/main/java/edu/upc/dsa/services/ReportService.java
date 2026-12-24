package edu.upc.dsa.services;

import java.util.List;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import edu.upc.dsa.domain.models.Report;
import edu.upc.dsa.domain.repository.JuegoManager;
import edu.upc.dsa.domain.repository.JuegoManagerImpl;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;


@Api(value = "/issue", description = "Reports de abusos de otros jugadores")
@Path("issue")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ReportService {

    private static final Logger LOGGER = LogManager.getLogger(ReportService.class);
    private final JuegoManager manager = JuegoManagerImpl.getInstance();

    @POST
    @ApiOperation(value = "Enviar un report", response = Report.class)
    @ApiResponses({@ApiResponse(code = 201, message = "¡Muchas gracias por enviar un report y mejorar la experiencia del jugador!"),
            @ApiResponse(code = 400, message = "Faltan datos para poder hacer el reprot")})
    public Response enviarReport(Report report) {
        if (report == null || report.getTitulo() == null || report.getTitulo().isBlank()
                || report.getMensaje() == null || report.getMensaje().isBlank()
                || report.getRemitente() == null) {
            throw new IllegalArgumentException("Faltan datos para poder hacer el report");
        }
        LOGGER.info("Report de {}: {}", report.getRemitente(), report.getTitulo());
        return Response.status(201).entity(report).build();
    }

    @GET
    @ApiOperation(value = "Lista de reports", response = Report.class, responseContainer = "List")
    @ApiResponses({@ApiResponse(code = 200, message = "Lista de reports")})
    public Response getReports() {
        return Response.ok(new GenericEntity<List<Report>>(manager.getReports()) { }).build();
    }
}
