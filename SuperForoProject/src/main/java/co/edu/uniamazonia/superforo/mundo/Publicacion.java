package co.edu.uniamazonia.superforo.mundo;

import java.util.ArrayList;

public abstract class Publicacion {
    private String idPublicacion;
    private String titulo;
    private String contenido;
    private String categoria;
    private String fecha;
    private boolean activa;
    private Usuario autor;
    private ArrayList<Comentario> comentarios;

    public Publicacion(String idPublicacion, String titulo, String contenido, String categoria, String fecha, Usuario autor) {
        if (idPublicacion == null || idPublicacion.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID de la publicación es obligatorio.");
        }
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new IllegalArgumentException("El título no puede estar vacío.");
        }
        if (autor == null) {
            throw new IllegalArgumentException("Toda publicación requiere un autor institucional.");
        }
        this.idPublicacion = idPublicacion.trim();
        this.titulo = titulo.trim();
        this.contenido = contenido;
        this.categoria = categoria;
        this.fecha = fecha;
        this.autor = autor;
        this.activa = true;
        this.comentarios = new ArrayList<>();
    }

    public boolean agregarComentario(Comentario c) {
        if (c == null || !this.activa) {
            return false;
        }
        for (Comentario existente : this.comentarios) {
            if (existente.getIdComentario().equalsIgnoreCase(c.getIdComentario())) {
                return false;
            }
        }
        this.comentarios.add(c);
        return true;
    }

    public abstract double calcularRelevancia();

    public String getIdPublicacion() { return idPublicacion; }
    public String getTitulo() { return titulo; }
    public String getContenido() { return contenido; }
    public String getCategoria() { return categoria; }
    public String getFecha() { return fecha; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public Usuario getAutor() { return autor; }
    public ArrayList<Comentario> getComentarios() { return comentarios; }
}
