package edu.upc.dsa;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.junit.Test;

public class ConfiguracionTest {

    @Test
    public void sinFicheroUsaLosValoresPorDefecto() throws Exception {
        Configuracion c = Configuracion.cargar(Path.of("no-existe.properties"));
        assertEquals("http://0.0.0.0:8080/dsaApp/", c.getBaseUri().toString());
        // 0.0.0.0 no sirve en el navegador: Swagger usa localhost.
        assertEquals("localhost:8080", c.swaggerHost(8080));
        assertEquals("http", c.getSwaggerScheme());
    }

    @Test
    public void produccionConNombrePublicoYHttps() throws Exception {
        Path f = Files.createTempFile("server", ".properties");
        try {
            Files.writeString(f, "server.baseUri=http://0.0.0.0:8080/dsaApp\nswagger.host=dsa3.upc.edu\nswagger.scheme=https\n");
            Configuracion c = Configuracion.cargar(f);
            assertEquals("http://0.0.0.0:8080/dsaApp/", c.getBaseUri().toString()); // añade la barra final
            assertEquals("dsa3.upc.edu", c.swaggerHost(8080));
            assertEquals("https", c.getSwaggerScheme());
        } finally {
            Files.deleteIfExists(f);
        }
    }

    @Test
    public void hostVacioSeIgnora() {
        Properties p = new Properties();
        p.setProperty("server.baseUri", "http://localhost:9090/dsaApp/");
        p.setProperty("swagger.host", "  ");
        assertEquals("localhost:9090", Configuracion.desdeProperties(p).swaggerHost(9090));
    }
}
