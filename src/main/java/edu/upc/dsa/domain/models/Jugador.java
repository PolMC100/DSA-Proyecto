package edu.upc.dsa.domain.models;

import javax.xml.bind.annotation.XmlTransient;
import java.util.ArrayList;
import java.util.List;

public class Jugador {
    private String idJugador;
    private String nombre;
    private String usuario;
    private String password;
    private boolean bot;
    // Vida base del perfil; vivo/muerto durante una partida pertenece a Participante.
    private int vida;
    private int experiencia;
    private int nivel;
    private int creditos;
    private List<Insignia> insignias = new ArrayList<>();

    private Inventario inventario;

    public Jugador() {
        this.vida = 100; // Valor inicial provisional, pendiente de acordar con el equipo.
        this.nivel = 1;
        this.creditos = 10000;
        this.inventario = new Inventario();
        this.insignias = new ArrayList<Insignia>();
    }

    public Jugador(String idJugador, String nombre, boolean bot) {
        this();
        this.idJugador = idJugador;
        this.nombre = nombre;
        this.bot = bot;
    }

    /** Constructor de compatibilidad; conserva el nivel indicado, incluido 0. */
    public Jugador(String id, String nombre, double saldo, int nivel) {
        this(id, nombre, false);
        setSaldo(saldo);
        this.nivel = nivel;
    }

    /** Copia del perfil para no exponer el estado interno del gestor. */
    public Jugador(Jugador jugador) {
        this.idJugador = jugador.idJugador;
        this.nombre = jugador.nombre;
        this.usuario = jugador.usuario;
        this.password = jugador.password;
        this.bot = jugador.bot;
        this.vida = jugador.vida;
        this.experiencia = jugador.experiencia;
        this.nivel = jugador.nivel;
        this.creditos = jugador.creditos;
        this.inventario = jugador.inventario == null ? null : new Inventario(jugador.inventario);
    }

    public String getIdJugador() { return idJugador; }
    public void setIdJugador(String idJugador) { this.idJugador = idJugador; }
    // Alias de compatibilidad con la tienda: un único identificador almacenado.
    public String getId() { return idJugador; }
    public void setId(String id) { this.idJugador = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    @XmlTransient
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public boolean isBot() { return bot; }
    public void setBot(boolean bot) { this.bot = bot; }
    public int getVida() { return vida; }
    public void setVida(int vida) { this.vida = vida; }
    public int getExperiencia() { return experiencia; }
    public void setExperiencia(int experiencia) { this.experiencia = experiencia; }
    public int getNivel() { return nivel; }
    public void setNivel(int nivel) { this.nivel = nivel; }
    public int getCreditos() { return creditos; }
    public void setCreditos(int creditos) { this.creditos = creditos; }

    /** Alias monetario de la tienda. Los créditos del proyecto son enteros. */
    public double getSaldo() { return creditos; }

    /** Alias de compatibilidad: rechaza saldos fraccionarios sin truncar ni redondear. */
    public void setSaldo(double saldo) {
        if (!Double.isFinite(saldo) || saldo < Integer.MIN_VALUE || saldo > Integer.MAX_VALUE
                || saldo != Math.rint(saldo)) {
            throw new IllegalArgumentException("El saldo debe ser un número entero dentro del rango int");
        }
        this.creditos = (int) saldo;
    }

    /** Inventario de este perfil; las consultas del gestor devuelven una copia completa. */
    public Inventario getInventario() { return inventario; }
    public void setInventario(Inventario inventario) { this.inventario = inventario; }

    @Override
    public String toString() {
        return "Jugador [idJugador=" + idJugador + ", nombre=" + nombre + ", bot=" + bot
                + ", vida=" + vida + ", experiencia=" + experiencia + ", nivel=" + nivel
                + ", creditos=" + creditos + "]";
    }

    public void addInsignia(Insignia insignia) {
        if (insignias == null){
            insignias = new ArrayList<>();
        }
        this.insignias.add(insignia);
    }

    public List<Insignia> getInsignias() {
        //INSIGNIAS DE EJEMPLO!
        if (insignias.isEmpty()){
            Insignia insignia1 = new Insignia("badge1", "https://avatars.githubusercontent.com/u/327376214?v=4&size=64");
            Insignia insignia2 = new Insignia("badge2", "https://avatars.githubusercontent.com/u/119286166?s=60&v=4");
            addInsignia(insignia1);
            addInsignia(insignia2);
        }
        return this.insignias; }
}
