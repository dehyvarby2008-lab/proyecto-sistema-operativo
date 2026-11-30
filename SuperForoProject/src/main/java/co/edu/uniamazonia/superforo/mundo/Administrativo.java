package co.edu.uniamazonia.superforo.mundo;

/**
 * Subclase de Usuario para personal administrativo.
 */
public class Administrativo extends Usuario {
    private String dependencia;
    private String cargo;

    public Administrativo(String idUsuario, String nombre, String correo, String contrasena, String dependencia, String cargo) {
        super(idUsuario, nombre, correo, contrasena);
        if (dependencia == null || dependencia.trim().isEmpty()) {
            throw new IllegalArgumentException("La dependencia no puede estar vacía.");
        }
        if (cargo == null || cargo.trim().isEmpty()) {
            throw new IllegalArgumentException("El cargo no puede estar vacío.");
        }
        this.dependencia = dependencia.trim();
        this.cargo = cargo.trim();
    }

    @Override
    public int obtenerNivelPrivilegio() {
        return 3;
    }

    @Override
    public void mostrarInformacion() {
        System.out.println("[Administrativo] " + getNombre() + " | Dependencia: " + dependencia + " | Cargo: " + cargo);
    }

    public String getDependencia() { return dependencia; }
    public String getCargo() { return cargo; }
}
