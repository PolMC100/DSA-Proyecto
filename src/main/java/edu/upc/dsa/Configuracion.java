package edu.upc.dsa;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Configuración del servidor para el despliegue (issue #76).
 *
 * Se lee de server.properties en la carpeta desde la que se lanza
 * {@code mvn exec:java} (la raíz del repo). Ese fichero NO se sube a git:
 * en el repo solo está server.properties.example. Si no existe, se usan los
 * valores por defecto, que valen tanto en local como en la máquina dsaN.upc.edu.
 *
 * <pre>
 * server.baseUri  = http://0.0.0.0:8080/dsaApp/   (0.0.0.0 = escuchar en todas las interfaces)
 * swagger.host    = dsaN.upc.edu                   (nombre público que verá el navegador)
 * swagger.scheme  = https                          (el proxy de la UPC sirve HTTPS)
 * </pre>
 */
public final class Configuracion {

    public static final String FICHERO = "server.properties";
    public static final String BASE_URI_POR_DEFECTO = "http://0.0.0.0:8080/dsaApp/";

    private final URI baseUri;
    private final String swaggerHost;
    private final String swaggerScheme;

    public Configuracion(URI baseUri, String swaggerHost, String swaggerScheme) {
        this.baseUri = baseUri;
        this.swaggerHost = vacioANull(swaggerHost);
        this.swaggerScheme = vacioANull(swaggerScheme) == null ? "http" : swaggerScheme.trim();
    }

    /** Lee ./server.properties si existe; si no, valores por defecto. */
    public static Configuracion cargar() throws IOException {
        return cargar(Paths.get(FICHERO));
    }

    public static Configuracion cargar(Path fichero) throws IOException {
        Properties p = new Properties();
        if (Files.exists(fichero)) {
            try (InputStream in = Files.newInputStream(fichero)) {
                p.load(in);
            }
        }
        return desdeProperties(p);
    }

    public static Configuracion desdeProperties(Properties p) {
        String base = p.getProperty("server.baseUri", BASE_URI_POR_DEFECTO).trim();
        if (!base.endsWith("/")) base = base + "/";
        return new Configuracion(URI.create(base), p.getProperty("swagger.host"), p.getProperty("swagger.scheme"));
    }

    public URI getBaseUri() { return baseUri; }

    /**
     * Host que Swagger pone en swagger.json para que "Try it out" llame a la URL buena.
     * Si no se configura, se usa el host y puerto en el que escucha el servidor
     * (0.0.0.0 no sirve para el navegador, así que en ese caso se usa localhost).
     */
    public String swaggerHost(int puertoReal) {
        if (swaggerHost != null) return swaggerHost;
        String host = baseUri.getHost();
        if (host == null || host.equals("0.0.0.0")) host = "localhost";
        return host + ":" + puertoReal;
    }

    public String getSwaggerScheme() { return swaggerScheme; }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
