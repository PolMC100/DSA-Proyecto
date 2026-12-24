package edu.upc.dsa.domain.models;

public class Report {
    private String fecha;
    private String titulo;
    private String mensaje;
    private String remitente;

    public Report() {
        //constructor vacío
    }

    public Report(String fecha, String titulo, String mensaje, String remitente) {
        this.fecha = fecha;
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.remitente = remitente;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getRemitente() {
        return remitente;
    }

    public void setRemitente(String remitente) {
        this.remitente = remitente;
    }

}
