package co.edu.uniamazonia.superforo.mundo;

public class AvisoOficial extends Publicacion {
    private String dependenciaEmisora;
    private int diasVigencia;

    public AvisoOficial(String idPublicacion, String titulo, String contenido, String categoria, String fecha, Usuario autor, String dependenciaEmisora, int diasVigencia) {
        super(idPublicacion, titulo, contenido, categoria, fecha, autor);
        if (!(autor instanceof Administrativo)) {
            throw new IllegalArgumentException("Solo el personal administrativo puede emitir avisos oficiales.");
        }
        if (diasVigencia <= 0) {
            throw new IllegalArgumentException("Los días de vigencia deben ser mayores a cero.");
        }
        this.dependenciaEmisora = dependenciaEmisora;
        this.diasVigencia = diasVigencia;
    }

    @Override
    public double calcularRelevancia() {
        return 50.0 + (diasVigencia * 1.5) + getComentarios().size();
    }

    public String getDependenciaEmisora() { return dependenciaEmisora; }
    public int getDiasVigencia() { return diasVigencia; }
}
