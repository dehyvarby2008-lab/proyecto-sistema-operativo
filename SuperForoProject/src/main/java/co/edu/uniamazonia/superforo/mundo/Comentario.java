package co.edu.uniamazonia.superforo.mundo;

public class Comentario {
    private String idComentario;
    private String contenido;
    private String fecha;
    private Usuario autor;
    private boolean esSolucion;

    public Comentario(String idComentario, String contenido, String fecha, Usuario autor) {
        if (idComentario == null || idComentario.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID del comentario no puede estar vacío.");
        }
        if (contenido == null || contenido.trim().isEmpty()) {
            throw new IllegalArgumentException("El comentario no puede estar vacío.");
        }
        if (autor == null) {
            throw new IllegalArgumentException("El comentario debe tener un autor válido.");
        }
        this.idComentario = idComentario.trim();
        this.contenido = contenido.trim();
        this.fecha = fecha;
        this.autor = autor;
        this.esSolucion = false;
    }

    public void marcarComoSolucion() {
        this.esSolucion = true;
    }

    public String getIdComentario() { return idComentario; }
    public String getContenido() { return contenido; }
    public String getFecha() { return fecha; }
    public Usuario getAutor() { return autor; }
    public boolean isEsSolucion() { return esSolucion; }
}
