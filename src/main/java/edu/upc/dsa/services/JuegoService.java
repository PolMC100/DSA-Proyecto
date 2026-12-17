package edu.upc.dsa.services;

import edu.upc.dsa.db.RegistroBD;
import edu.upc.dsa.domain.models.*;
import edu.upc.dsa.domain.models.Partida.Estado;
import edu.upc.dsa.domain.repository.JuegoManager;
import edu.upc.dsa.domain.repository.JuegoManagerImpl;
import io.swagger.annotations.*;
import io.swagger.models.auth.In;

import javax.ws.rs.*;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.*;

/** Recurso REST único, como DroneService en la referencia. */
@Api(value = "/", description = "Autentificación, Jugadores, tienda, partidas y resultados")
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class JuegoService {
    private final JuegoManager manager = JuegoManagerImpl.getInstance();

    @GET
    @Path("status")
    @ApiOperation(value = "Comprobar disponibilidad", response = Status.class)
    @ApiResponses({@ApiResponse(code=200, message ="Servidor activo")})
    public Status getStatus() { return new Status("ok"); }

    @POST
    @Path("auth/register")
    @ApiOperation(value = "Registrar un jugador con usuario y contraseña", response = Perfil.class)
    @ApiResponses({@ApiResponse(code = 201, message = "Jugador registrado"), @ApiResponse(code = 400, message = "Credenciales inválidas"), @ApiResponse(code = 409, message = "Usuario duplicado")})
    public Response registrarJugador(Credenciales datos) {
        if (datos == null) throw new IllegalArgumentException("Hacen falta usuario y contraseña");
        // Issue #57: el usuario puede estar en la BD aunque no esté en memoria (si se ha reiniciado el servidor).
        if (RegistroBD.existeUsuario(datos.getUsuario())) throw new IllegalStateException("El usuario ya está registrado");
        Jugador jugador = manager.registrarJugador(datos.getUsuario(), datos.getPassword());
        // Issue #50: además de en memoria, se guarda en MariaDB (si la BD no está, solo avisa en el log).
        RegistroBD.guardarJugador(jugador);
        return Response.status(201).entity(Perfil.from(jugador))
                .header("Cache-Control", "no-store").build();
    }

    @POST
    @Path("auth/login")
    @ApiOperation(value = "Comprobar usuario y contraseña", response = Perfil.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Login correcto"), @ApiResponse(code = 400, message = "Credenciales inválidas"), @ApiResponse(code = 401, message = "Usuario o contraseña incorrectos")})
    public Response login(Credenciales datos) {
        if (datos == null) throw new IllegalArgumentException("Hacen falta usuario y contraseña");
        // Issue #57: si el login es correcto en la BD, el jugador se carga en memoria para poder jugar y comprar.
        Jugador guardado = RegistroBD.login(datos.getUsuario(), datos.getPassword());
        if (guardado != null) manager.cargarJugador(guardado);
        try {
            return Response.ok(Perfil.from(manager.autenticarJugador(datos.getUsuario(), datos.getPassword())))
                    .header("Cache-Control", "no-store").build();
        } catch (SecurityException e) {
            throw new ClientErrorException("Usuario o contraseña incorrectos", 401);
        }
    }

    @POST
    @Path("jugadores")
    @ApiOperation(value = "Registrar un jugador humano", response = Perfil.class)
    @ApiResponses({@ApiResponse(code = 201, message = "Jugador creado"),
            @ApiResponse(code = 400, message = "Datos inválidos"), @ApiResponse(code = 409, message = "Duplicado")})
    public Response crearJugador(Perfil jugador) {
        if (jugador == null) throw new IllegalArgumentException("Hace falta el jugador");
        String id = jugador.getId() == null ? UUID.randomUUID().toString() : jugador.getId();
        return Response.status(201).entity(Perfil.from(manager.registrarJugador(id, jugador.getNombre(), false))).build();
    }

    //ISSUE #39 : Falta @GET para getJugadores, añado.

    @GET
    @Path("jugadores")
    @ApiOperation(value = "Listar todos los jugadores registrados", response = Perfil.class, responseContainer = "List")
    @ApiResponses({@ApiResponse(code = 200, message = "Lista de jugadores")})
    public Response getJugadores() {
        List<Perfil> perfiles = new ArrayList<>();
        for (Jugador j : manager.getJugadores()) {
            perfiles.add(Perfil.from(j));
        }
        return Response.ok(new GenericEntity<List<Perfil>>(perfiles) { }).build();
    }

    @GET
    @Path("jugadores/{id}")
    @ApiOperation(value = "Consultar perfil y progresión", response = Perfil.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Inventario del jugador"), @ApiResponse(code = 400, message = "Identificador inválido"), @ApiResponse(code = 404, message = "Jugador inexistente")})
    public Perfil getJugador(@PathParam("id") String id) { return Perfil.from(manager.getJugador(id)); }


    @GET
    @Path("jugadores/{id}/insignias")
    @ApiOperation(value = "Consultar insignias de un jugador", response = Insignia.class, responseContainer = "List")
    @ApiResponses({
            @ApiResponse(code = 200, message = "Insignias del jugador"),
            @ApiResponse(code = 404, message = "Jugador inexistente")
    })
    public Response getInsignias(@PathParam("id") String id) {
        Jugador jugador = manager.getJugador(id);
        if (jugador == null) {
            throw new NotFoundException();
        }

        List<Insignia> insignias = jugador.getInsignias();
        return Response.ok(new GenericEntity<List<Insignia>>(insignias) { }).build();
    }

    @PUT
    @Path("jugadores/{id}")
    @ApiOperation(value = "Actualizar usuario o contraseña del jugador", response = Perfil.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Perfil actualizado"),
            @ApiResponse(code = 400, message = "Datos inválidos"), @ApiResponse(code = 404, message = "Jugador inexistente")})
    public Perfil actualizarJugador(@PathParam("id") String id, ActualizarPerfil datos) {
        if (datos == null) throw new IllegalArgumentException("Hacen falta los datos a actualizar");
        Jugador jugador = manager.actualizarJugador(id, datos.getNombre(), datos.getPassword());
        // Issue #50: el cambio también se guarda en MariaDB (si la BD no está, solo avisa en el log).
        RegistroBD.actualizarJugador(jugador);
        return Perfil.from(jugador);
    }

    @DELETE
    @Path("jugadores/{id}")
    @ApiOperation(value = "Dar de baja un jugador")
    @ApiResponses({@ApiResponse(code = 204, message = "Jugador eliminado"),
            @ApiResponse(code = 400, message = "Identificador inválido"),
            @ApiResponse(code = 404, message = "Jugador inexistente"),
            @ApiResponse(code = 409, message = "El jugador participa en una partida activa")}) //Se comprueva que no se este en partida antes de eliminar
    public Response eliminarJugador(@PathParam("id") String id) {
        manager.eliminarJugador(id);
        RegistroBD.eliminarJugador(id);
        return Response.noContent().build();
    }


    @GET
    @Path("jugadores/{id}/inventario")
    @ApiOperation(value = "Consultar inventario", response = ContenidoInventario.class)
    public ContenidoInventario getInventario(@PathParam("id") String id) {
        return new ContenidoInventario(manager.getJugador(id).getInventario());
    }

    @POST
    @Path("jugadores/{id}/inventario/granadas/{nombre}/usar")
    @ApiOperation(value = "Consumir una granada", response = ContenidoInventario.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Granada consumida"),
            @ApiResponse(code = 400, message = "Parámetros inválidos"), @ApiResponse(code = 404, message = "Jugador inexistente"),
            @ApiResponse(code = 409, message = "No quedan granadas de ese tipo")})
    public ContenidoInventario usarGranada(@PathParam("id") String id, @PathParam("nombre") String nombre) {
        if (!manager.consumirGranada(id, nombre)) throw new ClientErrorException("No quedan granadas de " + nombre, 409);
        return getInventario(id);
    }

    @GET
    @Path("tienda/catalogo")
    @ApiOperation(value = "Consultar catálogo", response = Catalogo.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Catálogo disponible")})
    public Catalogo getCatalogo() {
        return new Catalogo(manager.getArmas().values(), manager.getGranadas().values(), manager.getComplementos().values());
    }

    @POST
    @Path("tienda/comprar")
    @ApiOperation(value = "Comprar y guardar saldo e inventario conjuntamente", response = Perfil.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Compra guardada"),
            @ApiResponse(code = 400, message = "Cantidad inválida"), @ApiResponse(code = 403, message = "Saldo o nivel insuficiente"),
            @ApiResponse(code = 404, message = "Recurso inexistente"), @ApiResponse(code = 409, message = "Objeto ya comprado")})
    public Perfil comprarObjeto(Compra compra) {
        if (compra == null) throw new IllegalArgumentException("Hace falta la compra");
        return Perfil.from(manager.comprar(compra.getJugadorId(), compra.getItemId(), compra.getCantidad()));
    }

    @POST
    @Path("partidas")
    @ApiOperation(value = "Crear con un humano y entre cero y nueve bots", response = Partida.class)
    @ApiResponses({@ApiResponse(code = 201, message = "Partida creada"),
            @ApiResponse(code = 400, message = "Datos inválidos"), @ApiResponse(code = 404, message = "Humano inexistente"),
            @ApiResponse(code = 409, message = "Máximo diez participantes")})
    public Response crearPartida(CrearPartida datos) {
        if (datos == null) throw new IllegalArgumentException("Hacen falta idJugadorHumano y numBots");
        return Response.status(201).entity(manager.crearPartida(datos.getIdJugadorHumano(), datos.getNumBots())).build();
    }

    @POST
    @Path("partidas/crear/{jugadorId}")
    @ApiOperation(value = "Crear una partida con nueve bots", response = Partida.class)
    @ApiResponses({@ApiResponse(code = 201, message = "Partida creada"),
            @ApiResponse(code = 400, message = "Identificador inválido"), @ApiResponse(code = 404, message = "Humano inexistente")})
    public Response crearPartidaRapida(@PathParam("jugadorId") String jugadorId) {
        return Response.status(201).entity(manager.crearPartida(jugadorId, Partida.MAX_PARTICIPANTES - 1)).build();
    }

    @GET
    @Path("partidas")
    @ApiOperation(value = "Listar partidas; admite filtro por estado", response = Partida.class, responseContainer = "List")
    @ApiResponses({@ApiResponse(code = 200, message = "Lista de partidas"),
            @ApiResponse(code = 400, message = "Estado inválido")})
    public Response getPartidas(@QueryParam("estado") String estado) {
        List<Partida> partidas = estado == null || estado.isBlank() ? manager.getPartidas()
                : manager.getPartidasPorEstado(Estado.valueOf(estado.trim().toUpperCase(Locale.ROOT)));
        return Response.ok(new GenericEntity<List<Partida>>(partidas) { }).build();
    }

    @GET
    @Path("partidas/{id}")
    @ApiOperation(value = "Consultar partida", response = Partida.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Partida encontrada"),
            @ApiResponse(code = 404, message = "Partida inexistente")})
    public Partida getPartida(@PathParam("id") String id) { return manager.getPartida(id); }

    @POST
    @Path("partidas/{id}/iniciar")
    @ApiOperation(value = "Iniciar partida", response = Partida.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Partida iniciada"),
            @ApiResponse(code = 404, message = "Partida inexistente"), @ApiResponse(code = 409, message = "La partida no está pendiente")})
    public Partida iniciarPartida(@PathParam("id") String id) { return manager.iniciarPartida(id); }

    @POST
    @Path("partidas/{id}/bajas")
    @ApiOperation(value = "Registrar una baja y actualizar el marcador")
    @ApiResponses({@ApiResponse(code = 201, message = "Baja registrada"),
            @ApiResponse(code = 400, message = "Datos inválidos o eliminación propia"),
            @ApiResponse(code = 404, message = "Partida o participante inexistente"),
            @ApiResponse(code = 409, message = "Partida no en curso o participante muerto")})
    public Response registrarBaja(@PathParam("id") String id, Baja baja) {
        if (baja == null) throw new IllegalArgumentException("Hacen falta idAsesino e idVictima");
        manager.registrarBaja(id, baja.getIdAsesino(), baja.getIdVictima());
        return Response.status(201).build();
    }

    @POST
    @Path("partidas/{id}/reapariciones")
    @ApiOperation(value = "Reaparecer en una partida en curso")
    @ApiResponses({@ApiResponse(code = 200, message = "Participante reaparecido"),
            @ApiResponse(code = 400, message = "Falta idJugador"),
            @ApiResponse(code = 404, message = "Partida o participante inexistente"),
            @ApiResponse(code = 409, message = "Partida no en curso o participante ya vivo")})
    public Response reaparecer(@PathParam("id") String id, Reaparicion datos) {
        if (datos == null || datos.getIdJugador() == null || datos.getIdJugador().isBlank()) {
            throw new IllegalArgumentException("Hace falta idJugador");
        }
        manager.reaparecer(id, datos.getIdJugador());
        return Response.ok().build();
    }

    @POST
    @Path("partidas/{id}/finalizar")
    @ApiOperation(value = "Finalizar partida y aplicar recompensas", response = Partida.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Partida finalizada"),
            @ApiResponse(code = 404, message = "Partida inexistente"), @ApiResponse(code = 409, message = "La partida no está en curso")})
    public Partida finalizarPartida(@PathParam("id") String id) { return manager.finalizarPartida(id); }

    @GET
    @Path("partidas/{id}/tiempo")
    @ApiOperation(value = "Consultar segundos restantes", response = Tiempo.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Tiempo restante"),
            @ApiResponse(code = 404, message = "Partida inexistente")})
    public Tiempo getTiempo(@PathParam("id") String id) { return new Tiempo(id, manager.getSegundosRestantes(id)); }

    @GET
    @Path("resultados/scoreboard/{partidaId}")
    @ApiOperation(value = "Consultar clasificación y recompensas", response = Scoreboard.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Marcador de la partida"),
            @ApiResponse(code = 404, message = "Partida inexistente")})
    public Scoreboard getScoreboard(@PathParam("partidaId") String id) { return manager.getScoreboard(id); }

    @POST
    @Path("resultados/{partidaId}/recompensas")
    @ApiOperation(value = "Reintentar pagos pendientes sin duplicarlos", response = Scoreboard.class)
    @ApiResponses({@ApiResponse(code = 200, message = "Recompensas aplicadas o ya procesadas"),
            @ApiResponse(code = 404, message = "Partida inexistente"), @ApiResponse(code = 409, message = "La partida aún no ha finalizado")})
    public Scoreboard aplicarRecompensas(@PathParam("partidaId") String id) {
        manager.aplicarRecompensas(id);
        return manager.getScoreboard(id);
    }

    // Los cuerpos y vistas pequeños se agrupan aquí; no tienen lógica de negocio.
    @ApiModel(description = "Usuario y contrasña para registro o login")
    public static class Credenciales {
        @ApiModelProperty(example = "jugador1", required= true)
        private String usuario;
        @ApiModelProperty(example = "Password1!", required = true)
        private String password;

        public Credenciales() { }
        public String getUsuario() { return usuario; }
        public void setUsuario(String usuario) { this.usuario = usuario; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    @ApiModel(description = "Datos modificables del perfil del jugador")
    public static class ActualizarPerfil {
        @ApiModelProperty(example = "NuevoNombre")
        private String nombre;
        @ApiModelProperty(example = "NuevaPass1!")
        private String password;

        public ActualizarPerfil() { }
        public ActualizarPerfil(String nombre, String password) {
            this.nombre = nombre;
            this.password = password;
        }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }


    @ApiModel(description = "Perfil del jugador")
    public static class Perfil {
        public static Perfil from(edu.upc.dsa.domain.models.Jugador jugador) {
            return new Perfil(jugador.getIdJugador(), jugador.getNombre(), jugador.getNivel(),
                    jugador.getExperiencia(), jugador.getCreditos());
        }
        @ApiModelProperty(example = "J1")
        private String id;
        @ApiModelProperty(example = "Jugador 1", required = true)
        private String nombre;
        @ApiModelProperty(example ="1")
        private int nivel;
        @ApiModelProperty(example ="0")
        private int experiencia;
        @ApiModelProperty(example ="0")
        private int creditos;

        public Perfil() {

        }
        public Perfil(String id, String nombre, int nivel, int experiencia, int creditos) {
            this.id = id;
            this.nombre = nombre;
            this.nivel = nivel;
            this.experiencia = experiencia;
            this.creditos = creditos;
        }
        //Getters y Setters
        public String getId() {
            return id;
        }
        public void setId(String id) {
            this.id = id;
        }
        public String getNombre() {
            return nombre;
        }
        public void setNombre(String nombre) {
            this.nombre = nombre;
        }
        public int getNivel() {
            return nivel;
        }
        public void setNivel(int nivel) {
            this.nivel = nivel;
        }
        public int getExperiencia() {
            return experiencia;
        }
        public void setExperiencia(int experiencia) {
            this.experiencia = experiencia;
        }
        public int getCreditos() {
            return creditos;
        }
        public void setCreditos(int creditos) {
            this.creditos = creditos;
        }
    }

    @ApiModel(description = "Datos de compra en la tienda")
    public static class Compra {
        @ApiModelProperty(example = "J1", required = true)
        private String jugadorId;
        @ApiModelProperty(example = "Pistola", required = true)
        private String itemId;
        @ApiModelProperty(example = "1")
        private int cantidad = 1;

        public Compra() {

        }

        public Compra(String jugadorId, String itemId) {
            this.jugadorId = jugadorId;
            this.itemId = itemId;
        }

        public Compra(String jugadorId, String itemId, int cantidad) {
            this(jugadorId, itemId);
            this.cantidad = cantidad;
        }

        public int getCantidad() { return cantidad; }
        public void setCantidad(int cantidad) { this.cantidad = cantidad; }

        //Getters y Setters
        public String getJugadorId() {
            return jugadorId;
        }
        public void setJugadorId(String jugadorId) {
            this.jugadorId = jugadorId;
        }
        public String getItemId() {
            return itemId;
        }
        public void setItemId(String itemId) {
            this.itemId = itemId;
        }
    }

    @ApiModel(description = "Datos para crear una partida")
    public static class CrearPartida {
        @ApiModelProperty(example = "J1", required = true)
        private String idJugadorHumano;
        @ApiModelProperty(example = "3", required = true)
        private int numBots;

        public CrearPartida() {
        }

        public CrearPartida(String idJugadorHumano, int numBots) {
            this.idJugadorHumano = idJugadorHumano;
            this.numBots = numBots;
        }

        public String getIdJugadorHumano() { return idJugadorHumano; }
        public void setIdJugadorHumano(String idJugadorHumano) { this.idJugadorHumano = idJugadorHumano; }

        public int getNumBots() { return numBots; }
        public void setNumBots(int numBots) { this.numBots = numBots; }
    }

    @ApiModel(description = "Baja registrada en una partida")
    public static class Baja {
        @ApiModelProperty(example = "J1", required = true)
        private String idAsesino;
        @ApiModelProperty(example = "bot-1", required = true)
        private String idVictima;

        public Baja() {
        }

        public Baja(String idAsesino, String idVictima) {
            this.idAsesino = idAsesino;
            this.idVictima = idVictima;
        }

        public String getIdAsesino() { return idAsesino; }
        public void setIdAsesino(String idAsesino) { this.idAsesino = idAsesino; }

        public String getIdVictima() { return idVictima; }
        public void setIdVictima(String idVictima) { this.idVictima = idVictima; }
    }

    @ApiModel(description = "Jugador que reaparece en partida")
    public static class Reaparicion {
        @ApiModelProperty(example = "bot-1", required = true)
        private String idJugador;

        public Reaparicion() {
        }

        public Reaparicion(String idJugador) {
            this.idJugador = idJugador;
        }

        public String getIdJugador() { return idJugador; }
        public void setIdJugador(String idJugador) { this.idJugador = idJugador; }
    }

    public static class Tiempo {
        private String idPartida;
        private long segundosRestantes;

        public Tiempo() {
        }

        public Tiempo(String idPartida, long segundosRestantes) {
            this.idPartida = idPartida;
            this.segundosRestantes = segundosRestantes;
        }

        public String getIdPartida() { return idPartida; }
        public void setIdPartida(String idPartida) { this.idPartida = idPartida; }

        public long getSegundosRestantes() { return segundosRestantes; }
        public void setSegundosRestantes(long segundosRestantes) { this.segundosRestantes = segundosRestantes; }
    }

    public static class Catalogo {
        private List<Arma> armas;
        private List<Granada> granadas;
        private List<Complemento> complementos;
        public Catalogo() { }
        public Catalogo(Collection<Arma> armas, Collection<Granada> granadas, Collection<Complemento> complementos) {
            this.armas = new ArrayList<>(armas);
            this.granadas = new ArrayList<>(granadas);
            this.complementos = new ArrayList<>(complementos);
        }
        public List<Arma> getArmas() { return armas; }
        public void setArmas(List<Arma> armas) { this.armas = armas; }
        public List<Granada> getGranadas() { return granadas; }
        public void setGranadas(List<Granada> granadas) { this.granadas = granadas; }
        public List<Complemento> getComplementos() { return complementos; }
        public void setComplementos(List<Complemento> complementos) { this.complementos = complementos; }
    }

    public static class ContenidoInventario {
        private List<Arma> armas;
        private List<GranadaCantidad> granadas;
        private List<Complemento> complementos;

        public ContenidoInventario() { }

        public ContenidoInventario(Inventario inventario) {
            this.armas = new ArrayList<>(inventario.getArmas());
            this.complementos = new ArrayList<>(inventario.getComplementos());
            this.granadas = new ArrayList<>();
            inventario.getGranadas().forEach((nombre, cantidad) -> granadas.add(new GranadaCantidad(nombre, cantidad)));
        }

        public List<Arma> getArmas() { return armas; }
        public void setArmas(List<Arma> armas) { this.armas = armas; }
        public List<GranadaCantidad> getGranadas() { return granadas; }
        public void setGranadas(List<GranadaCantidad> granadas) { this.granadas = granadas; }
        public List<Complemento> getComplementos() { return complementos; }
        public void setComplementos(List<Complemento> complementos) { this.complementos = complementos; }

        public static class GranadaCantidad {
            private String nombre;
            private int cantidad;
            public GranadaCantidad() { }
            public GranadaCantidad(String nombre, int cantidad) { this.nombre = nombre; this.cantidad = cantidad; }
            public String getNombre() { return nombre; }
            public void setNombre(String nombre) { this.nombre = nombre; }
            public int getCantidad() { return cantidad; }
            public void setCantidad(int cantidad) { this.cantidad = cantidad; }
        }
    }

    public static class Status {
        private String status;

        public Status() {
        }

        public Status(String status) {
            this.status = status;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
}
