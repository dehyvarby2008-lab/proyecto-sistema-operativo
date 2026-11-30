package co.edu.uniamazonia.superforo.mundo;

/**
 * Superclase abstracta Usuario con validaciones defensivas.
 */
public abstract class Usuario {
    private String idUsuario;
    private String nombre;
    private String correoInstitucional;
    private String contrasena;
    private boolean activo;

    public Usuario(String idUsuario, String nombre, String correoInstitucional, String contrasena) {
        if (idUsuario == null || idUsuario.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID de usuario no puede estar vacío.");
        }
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        if (correoInstitucional == null || !correoInstitucional.toLowerCase().endsWith("@udla.edu.co")) {
            throw new IllegalArgumentException("El correo debe ser institucional (@udla.edu.co).");
        }
        if (contrasena == null || contrasena.length() < 4) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 4 caracteres.");
        }
        this.idUsuario = idUsuario.trim();
        this.nombre = nombre.trim();
        this.correoInstitucional = correoInstitucional.trim().toLowerCase();
        this.contrasena = contrasena;
        this.activo = true;
    }

    public boolean autenticar(String clave) {
        return this.activo && this.contrasena.equals(clave);
    }

    public abstract int obtenerNivelPrivilegio();
    public abstract void mostrarInformacion();

    public String getIdUsuario() { return idUsuario; }
    public String getNombre() { return nombre; }
    public String getCorreoInstitucional() { return correoInstitucional; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
