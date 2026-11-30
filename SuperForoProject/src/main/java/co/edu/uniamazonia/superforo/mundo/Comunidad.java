package co.edu.uniamazonia.superforo.mundo;

import java.util.ArrayList;

public class Comunidad implements Moderacion {
    private String idComunidad;
    private String nombre;
    private String descripcion;
    private boolean activa;
    private ArrayList<Publicacion> publicaciones;

    public Comunidad(String idComunidad, String nombre, String descripcion) {
        if (idComunidad == null || idComunidad.trim().isEmpty() || nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID y el nombre de la comunidad son obligatorios.");
        }
        this.idComunidad = idComunidad.trim();
        this.nombre = nombre.trim();
        this.descripcion = descripcion;
        this.activa = true;
        this.publicaciones = new ArrayList<>();
    }

    public Publicacion buscarPublicacion(String id) {
        if (id == null) return null;
        for (Publicacion p : this.publicaciones) {
            if (p.getIdPublicacion().equalsIgnoreCase(id.trim())) {
                return p;
            }
        }
        return null;
    }

    public boolean agregarPublicacion(Publicacion p) {
        if (p == null || !this.activa || buscarPublicacion(p.getIdPublicacion()) != null) {
            return false;
        }
        if (!verificarNormas(p.getTitulo() + " " + p.getContenido())) {
            throw new IllegalArgumentException("La publicación infringe las normas de respeto institucional.");
        }
        this.publicaciones.add(p);
        return true;
    }

    public ArrayList<Publicacion> filtrarPorCategoria(String categoria) {
        ArrayList<Publicacion> resultado = new ArrayList<>();
        if (categoria == null) return resultado;
        for (Publicacion p : this.publicaciones) {
            if (p.isActiva() && p.getCategoria().equalsIgnoreCase(categoria.trim())) {
                resultado.add(p);
            }
        }
        return resultado;
    }

    public double calcularPromedioRelevancia() {
        if (this.publicaciones.isEmpty()) {
            return 0.0;
        }
        double suma = 0.0;
        int activas = 0;
        for (Publicacion p : this.publicaciones) {
            if (p.isActiva()) {
                suma += p.calcularRelevancia();
                activas++;
            }
        }
        return activas == 0 ? 0.0 : suma / activas;
    }

    public boolean inactivarPublicacion(String idPub, String motivo) {
        Publicacion p = buscarPublicacion(idPub);
        if (p != null && p.isActiva()) {
            p.setActiva(false);
            return true;
        }
        return false;
    }

    public boolean moderarPublicacion(Usuario moderador, String idPub, String motivo) {
        if (moderador == null || moderador.obtenerNivelPrivilegio() < 2) {
            throw new IllegalArgumentException("El usuario no tiene privilegios de moderación.");
        }
        return inactivarPublicacion(idPub, motivo);
    }

    @Override
    public boolean verificarNormas(String contenido) {
        if (contenido == null) return false;
        String texto = contenido.toLowerCase();
        return !texto.contains("spam") && !texto.contains("ofensa") && !texto.contains("publicidad externa");
    }

    @Override
    public void inactivarPorInfraccion(String motivo) {
        this.activa = false;
    }

    public String getIdComunidad() { return idComunidad; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public boolean isActiva() { return activa; }
    public ArrayList<Publicacion> getPublicaciones() { return publicaciones; }
}
