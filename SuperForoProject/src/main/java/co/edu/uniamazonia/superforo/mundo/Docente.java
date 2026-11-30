package co.edu.uniamazonia.superforo.mundo;

public class Docente extends Usuario {
    private String facultad;
    private boolean esCoordinador;

    public Docente(String idUsuario, String nombre, String correoInstitucional, String contrasena, String facultad, boolean esCoordinador) {
        super(idUsuario, nombre, correoInstitucional, contrasena);
        if (facultad == null || facultad.trim().isEmpty()) {
            throw new IllegalArgumentException("La facultad no puede estar vacía.");
        }
        this.facultad = facultad.trim();
        this.esCoordinador = esCoordinador;
    }

    @Override
    public int obtenerNivelPrivilegio() {
        return 2;
    }

    @Override
    public void mostrarInformacion() {
        System.out.println("[Docente] " + getNombre() + " | Facultad: " + facultad + " | Coordinador: " + esCoordinador);
    }

    public String getFacultad() { return facultad; }
    public boolean isEsCoordinador() { return esCoordinador; }
}
