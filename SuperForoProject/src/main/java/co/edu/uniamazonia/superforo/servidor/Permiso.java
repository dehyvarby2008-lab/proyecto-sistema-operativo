package co.edu.uniamazonia.superforo.servidor;

/**
 * Niveles de permiso para la Matriz de Control de Acceso (ACL) del servidor.
 */
public enum Permiso {
    DENEGADO,
    LECTURA,
    ESCRITURA,
    LECTURA_ESCRITURA;

    public boolean puedeLeer() {
        return this == LECTURA || this == LECTURA_ESCRITURA;
    }

    public boolean puedeEscribir() {
        return this == ESCRITURA || this == LECTURA_ESCRITURA;
    }
}
