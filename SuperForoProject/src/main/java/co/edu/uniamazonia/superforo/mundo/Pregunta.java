package co.edu.uniamazonia.superforo.mundo;

public class Pregunta extends Publicacion {
    private boolean resuelta;

    public Pregunta(String idPublicacion, String titulo, String contenido, String categoria, String fecha, Usuario autor) {
        super(idPublicacion, titulo, contenido, categoria, fecha, autor);
        this.resuelta = false;
    }

    public void marcarResuelta(String idComentarioSolucion) {
        for (Comentario c : getComentarios()) {
            if (c.getIdComentario().equalsIgnoreCase(idComentarioSolucion)) {
                c.marcarComoSolucion();
                this.resuelta = true;
                break;
            }
        }
    }

    @Override
    public double calcularRelevancia() {
        double base = 10.0 + (getComentarios().size() * 2.5);
        return resuelta ? base + 15.0 : base;
    }

    public boolean isResuelta() {
        return resuelta;
    }
}
