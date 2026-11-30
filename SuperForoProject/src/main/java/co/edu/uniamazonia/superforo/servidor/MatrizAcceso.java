package co.edu.uniamazonia.superforo.servidor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Matriz de Control de Acceso (ACL) del Servidor de Archivos Concurrente.
 * Define qué roles y usuarios tienen permisos de lectura o escritura sobre cada archivo .txt.
 */
public class MatrizAcceso {
    // Mapa: rol -> (nombreArchivo -> Permiso)
    private final Map<String, Map<String, Permiso>> permisosPorRol = new ConcurrentHashMap<>();
    // Mapa opcional de excepciones por correo de usuario -> (nombreArchivo -> Permiso)
    private final Map<String, Map<String, Permiso>> permisosPorUsuario = new ConcurrentHashMap<>();

    public MatrizAcceso() {
        inicializarMatrizPorDefecto();
    }

    private void inicializarMatrizPorDefecto() {
        // Permisos para Estudiante
        Map<String, Permiso> est = new ConcurrentHashMap<>();
        est.put("comunidad_COM-01.txt", Permiso.LECTURA_ESCRITURA);
        est.put("comunidad_COM-02.txt", Permiso.LECTURA_ESCRITURA);
        est.put("comunidad_COM-03.txt", Permiso.LECTURA_ESCRITURA);
        est.put("avisos_oficiales.txt", Permiso.LECTURA); // Solo lectura: no puede emitir avisos
        est.put("reporte_superforo.txt", Permiso.LECTURA);
        est.put("usuarios.txt", Permiso.DENEGADO);
        permisosPorRol.put("Estudiante", est);

        // Permisos para Docente
        Map<String, Permiso> doc = new ConcurrentHashMap<>();
        doc.put("comunidad_COM-01.txt", Permiso.LECTURA_ESCRITURA);
        doc.put("comunidad_COM-02.txt", Permiso.LECTURA_ESCRITURA);
        doc.put("comunidad_COM-03.txt", Permiso.LECTURA_ESCRITURA);
        doc.put("avisos_oficiales.txt", Permiso.LECTURA);
        doc.put("reporte_superforo.txt", Permiso.LECTURA_ESCRITURA);
        doc.put("usuarios.txt", Permiso.DENEGADO);
        permisosPorRol.put("Docente", doc);

        // Permisos para Administrativo
        Map<String, Permiso> adm = new ConcurrentHashMap<>();
        adm.put("comunidad_COM-01.txt", Permiso.LECTURA_ESCRITURA);
        adm.put("comunidad_COM-02.txt", Permiso.LECTURA_ESCRITURA);
        adm.put("comunidad_COM-03.txt", Permiso.LECTURA_ESCRITURA);
        adm.put("avisos_oficiales.txt", Permiso.LECTURA_ESCRITURA);
        adm.put("reporte_superforo.txt", Permiso.LECTURA_ESCRITURA);
        adm.put("usuarios.txt", Permiso.LECTURA_ESCRITURA);
        permisosPorRol.put("Administrativo", adm);
    }

    public Permiso consultarPermiso(String correo, String rol, String archivo) {
        if (archivo == null || rol == null) {
            return Permiso.DENEGADO;
        }
        String nombreLimpio = sanitizarNombreArchivo(archivo);
        if (correo != null) {
            Map<String, Permiso> mapaUsuario = permisosPorUsuario.get(correo.toLowerCase());
            if (mapaUsuario != null && mapaUsuario.containsKey(nombreLimpio)) {
                return mapaUsuario.get(nombreLimpio);
            }
        }
        Map<String, Permiso> mapaRol = permisosPorRol.get(rol);
        if (mapaRol == null) {
            return Permiso.DENEGADO;
        }
        return mapaRol.getOrDefault(nombreLimpio, Permiso.DENEGADO);
    }

    public boolean puedeLeer(String correo, String rol, String archivo) {
        return consultarPermiso(correo, rol, archivo).puedeLeer();
    }

    public boolean puedeEscribir(String correo, String rol, String archivo) {
        return consultarPermiso(correo, rol, archivo).puedeEscribir();
    }

    public void asignarPermisoUsuario(String correo, String archivo, Permiso permiso) {
        permisosPorUsuario
                .computeIfAbsent(correo.toLowerCase(), k -> new ConcurrentHashMap<>())
                .put(sanitizarNombreArchivo(archivo), permiso);
    }

    public String obtenerResumenMatriz(String correo, String rol) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== MATRIZ DE ACCESO (ACL) PARA ").append(correo).append(" [").append(rol).append("] ===\n");
        String[] archivos = {
            "comunidad_COM-01.txt", "comunidad_COM-02.txt", "comunidad_COM-03.txt",
            "avisos_oficiales.txt", "reporte_superforo.txt", "usuarios.txt"
        };
        for (String a : archivos) {
            sb.append(String.format(" - %-24s : %s%n", a, consultarPermiso(correo, rol, a)));
        }
        return sb.toString();
    }

    public static String sanitizarNombreArchivo(String nombre) {
        if (nombre == null) return "";
        // Evita Path Traversal (../)
        return nombre.replace("\\", "/").replaceAll(".*/", "").trim();
    }
}
