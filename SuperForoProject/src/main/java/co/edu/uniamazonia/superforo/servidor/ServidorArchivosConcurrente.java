package co.edu.uniamazonia.superforo.servidor;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Servidor de Archivos Concurrente y Seguro (Opción 2 - Sistemas Operativos).
 * - Atiende múltiples clientes de forma concurrente (1 hilo por conexión).
 * - Controla la concurrencia Lectores-Escritores con GestorBloqueos (sin deadlocks).
 * - Optimiza lecturas mediante CacheMemoriaCompartida (MappedByteBuffer / mmap).
 * - Exige autenticación y valida permisos mediante MatrizAcceso (ACL).
 */
public class ServidorArchivosConcurrente {
    public static final int PUERTO_POR_DEFECTO = 5050;

    private final int puerto;
    private final File directorioDatos;
    private final GestorBloqueos gestorBloqueos;
    private final MatrizAcceso matrizAcceso;
    private final CacheMemoriaCompartida cacheShm;
    private final AtomicInteger clientesActivos = new AtomicInteger(0);
    private volatile boolean ejecutando = true;

    public ServidorArchivosConcurrente(int puerto, String rutaDatos) throws IOException {
        this.puerto = puerto;
        this.directorioDatos = new File(rutaDatos);
        if (!directorioDatos.exists()) {
            directorioDatos.mkdirs();
        }
        this.gestorBloqueos = new GestorBloqueos();
        this.matrizAcceso = new MatrizAcceso();
        this.cacheShm = new CacheMemoriaCompartida(directorioDatos);
        inicializarRepositorioPorDefecto();
    }

    private void inicializarRepositorioPorDefecto() throws IOException {
        crearSiNoExiste("usuarios.txt",
                "Estudiante;U01;Dehyvar Valderrama;dehy.valderrama@udla.edu.co;1234;Ingeniería de Sistemas;3\n" +
                "Docente;U02;Yuber Castro;yu.castro@udla.edu.co;admin123;Ingeniería;true\n" +
                "Estudiante;U03;Juan Camilo Salazar;j.salazar@udla.edu.co;1234;Ingeniería de Sistemas;3\n" +
                "Estudiante;U04;Oscar Padilla;o.padilla@udla.edu.co;1234;Ingeniería de Sistemas;3\n" +
                "Administrativo;U05;Laura Gómez;laura.gomez@udla.edu.co;chaira123;Administración La Chaira;Auxiliar administrativo\n");

        crearSiNoExiste("comunidad_COM-01.txt",
                "PREGUNTA;PUB-01;" + b64("¿Cómo configurar Java en IntelliJ?") + ";" + b64("Tengo dudas con el JDK 21 y Maven.") + ";Académico;2026-11-20;dehy.valderrama@udla.edu.co;true\n" +
                "COMENTARIO;PUB-01;COM-01;" + b64("Descarga Temurin OpenJDK 21 y configúralo en Project Structure.") + ";2026-11-20;yu.castro@udla.edu.co;true\n" +
                "PREGUNTA;PUB-03;" + b64("¿Buenas prácticas para Colecciones dinámicas?") + ";" + b64("¿Es mejor ArrayList que arreglos nativos?") + ";Programación;2026-11-20;j.salazar@udla.edu.co;false\n");

        crearSiNoExiste("comunidad_COM-02.txt", "");
        crearSiNoExiste("comunidad_COM-03.txt", "");

        crearSiNoExiste("avisos_oficiales.txt",
                "AVISO;PUB-02;COM-01;" + b64("Sustentación Entregable Final UML v2.0") + ";" + b64("Recordatorio de sustentación oral obligatoria.") + ";Convocatoria;2026-11-20;laura.gomez@udla.edu.co;" + b64("Facultad de Ingeniería") + ";5\n");

        crearSiNoExiste("reporte_superforo.txt",
                "=== REPORTE INICIAL SUPERFORO UNIAMAZONIA ===\nServidor concurrente listo.\n");
    }

    private void crearSiNoExiste(String nombre, String contenidoInicial) throws IOException {
        File f = new File(directorioDatos, nombre);
        if (!f.exists()) {
            Files.writeString(f.toPath(), contenidoInicial, StandardCharsets.UTF_8);
        }
    }

    public void iniciar() {
        System.out.println("============================================================");
        System.out.println(" SERVIDOR DE ARCHIVOS CONCURRENTE - SUPERFORO UNIAMAZONIA");
        System.out.println(" Puerto TCP : " + puerto);
        System.out.println(" Repositorio: " + directorioDatos.getAbsolutePath());
        System.out.println("============================================================");

        try (ServerSocket serverSocket = new ServerSocket(puerto)) {
            while (ejecutando) {
                Socket clienteSocket = serverSocket.accept();
                int total = clientesActivos.incrementAndGet();
                System.out.println("[CONEXION] Cliente conectado desde " + clienteSocket.getRemoteSocketAddress()
                        + " | Clientes activos: " + total);
                Thread hilo = new Thread(new ManejadorCliente(clienteSocket));
                hilo.start();
            }
        } catch (IOException e) {
            System.err.println("[ERROR-SERVIDOR] " + e.getMessage());
        }
    }

    private String leerArchivoDisco(String nombreArchivo) throws IOException {
        File f = new File(directorioDatos, nombreArchivo);
        if (!f.exists()) {
            return "";
        }
        return Files.readString(f.toPath(), StandardCharsets.UTF_8);
    }

    private void escribirArchivoDisco(String nombreArchivo, String contenido) throws IOException {
        File f = new File(directorioDatos, nombreArchivo);
        Files.writeString(f.toPath(), contenido, StandardCharsets.UTF_8);
    }

    private static String b64(String texto) {
        return Base64.getEncoder().encodeToString((texto == null ? "" : texto).getBytes(StandardCharsets.UTF_8));
    }

    private static String unb64(String b64Texto) {
        if (b64Texto == null || b64Texto.isEmpty()) return "";
        return new String(Base64.getDecoder().decode(b64Texto), StandardCharsets.UTF_8);
    }

    /**
     * Hilo independiente asignado por cada solicitud de conexión recibida.
     */
    private class ManejadorCliente implements Runnable {
        private final Socket socket;
        private String usuarioCorreo = null;
        private String usuarioRol = null;

        ManejadorCliente(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

                String linea;
                while ((linea = in.readLine()) != null) {
                    String respuesta = procesarComando(linea);
                    out.println(respuesta);
                    if (linea.equals("QUIT")) {
                        break;
                    }
                }
            } catch (IOException e) {
                System.out.println("[DESCONEXION-FORZADA] Hilo #" + Thread.currentThread().getId()
                        + " (" + (usuarioCorreo != null ? usuarioCorreo : "sin autenticar") + "): " + e.getMessage());
            } finally {
                // Garantiza liberación de bloqueos ante finalización forzada o caída del cliente
                gestorBloqueos.liberarTodosLosLocksDelHiloActual();
                try {
                    socket.close();
                } catch (IOException ignored) {}
                int restantes = clientesActivos.decrementAndGet();
                System.out.println("[DESCONEXION] Hilo #" + Thread.currentThread().getId()
                        + " finalizado | Clientes activos: " + restantes);
            }
        }

        private String procesarComando(String linea) {
            String[] partes = linea.split("\\|", -1);
            String cmd = partes[0].trim().toUpperCase();

            try {
                switch (cmd) {
                    case "AUTH":
                        return manejarAuth(partes);
                    case "REGISTER_ESTUDIANTE":
                        return manejarRegistroEstudiante(partes);
                    case "REGISTER_USUARIO":
                        return manejarRegistroAdmin(partes);
                    case "GET_USERS":
                        return manejarGetUsers();
                    case "LIST_FILES":
                        return manejarListFiles();
                    case "READ":
                        return manejarRead(partes);
                    case "WRITE":
                        return manejarWrite(partes);
                    case "APPEND_LINE":
                        return manejarAppendLine(partes);
                    case "CACHE_STATS":
                        if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
                        return "OK|" + b64(cacheShm.obtenerEstadisticas());
                    case "ACL_INFO":
                        if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
                        return "OK|" + b64(matrizAcceso.obtenerResumenMatriz(usuarioCorreo, usuarioRol));
                    case "QUIT":
                        return "OK|Adios";
                    default:
                        return "ERROR|Comando desconocido: " + cmd;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "ERROR_TIMEOUT|Posible contención o interrupción al adquirir bloqueo.";
            } catch (Exception e) {
                return "ERROR|" + e.getMessage();
            }
        }

        private boolean estaAutenticado() {
            return usuarioCorreo != null && usuarioRol != null;
        }

        private String manejarAuth(String[] partes) throws InterruptedException, IOException {
            if (partes.length < 3) return "ERROR|Uso: AUTH|correo|clave";
            String correo = partes[1].trim().toLowerCase();
            String clave = partes[2];

            if (!gestorBloqueos.adquirirLectura("usuarios.txt")) {
                return "ERROR_TIMEOUT|No se pudo adquirir bloqueo de lectura en usuarios.txt";
            }
            try {
                String contenido = leerArchivoDisco("usuarios.txt");
                for (String reg : contenido.split("\n")) {
                    if (reg.trim().isEmpty()) continue;
                    String[] c = reg.split(";", -1);
                    if (c.length >= 7 && c[3].trim().equalsIgnoreCase(correo) && c[4].equals(clave)) {
                        this.usuarioRol = c[0].trim();
                        this.usuarioCorreo = c[3].trim().toLowerCase();
                        System.out.println("[AUTH-OK] " + usuarioCorreo + " (" + usuarioRol + ") en Hilo #" + Thread.currentThread().getId());
                        return "OK|" + reg;
                    }
                }
                System.out.println("[AUTH-FAIL] Intento fallido para: " + correo);
                return "ERROR_AUTH|Correo o contraseña incorrectos.";
            } finally {
                gestorBloqueos.liberarLectura("usuarios.txt");
            }
        }

        private String manejarGetUsers() throws InterruptedException, IOException {
            if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
            if (!gestorBloqueos.adquirirLectura("usuarios.txt")) {
                return "ERROR_TIMEOUT|Timeout leyendo usuarios.";
            }
            try {
                String contenido = leerArchivoDisco("usuarios.txt");
                // Se envían metadatos sin contraseña para reconstruir autores en la GUI
                StringBuilder sb = new StringBuilder();
                for (String reg : contenido.split("\n")) {
                    if (reg.trim().isEmpty()) continue;
                    String[] c = reg.split(";", -1);
                    if (c.length >= 7) {
                        sb.append(c[0]).append(";").append(c[1]).append(";").append(c[2]).append(";")
                          .append(c[3]).append(";****;").append(c[5]).append(";").append(c[6]).append("\n");
                    }
                }
                return "OK|" + b64(sb.toString());
            } finally {
                gestorBloqueos.liberarLectura("usuarios.txt");
            }
        }

        private String manejarRegistroEstudiante(String[] partes) throws InterruptedException, IOException {
            // Uso: REGISTER_ESTUDIANTE|id|nombre|correo|clave|programa|semestre
            if (partes.length < 7) return "ERROR|Datos incompletos para registrar estudiante.";
            String nuevoReg = "Estudiante;" + partes[1].trim() + ";" + partes[2].trim() + ";"
                    + partes[3].trim().toLowerCase() + ";" + partes[4] + ";" + partes[5].trim() + ";" + partes[6].trim();
            return insertarUsuarioSiNoExiste(partes[1].trim(), partes[3].trim().toLowerCase(), nuevoReg);
        }

        private String manejarRegistroAdmin(String[] partes) throws InterruptedException, IOException {
            if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
            if (!matrizAcceso.puedeEscribir(usuarioCorreo, usuarioRol, "usuarios.txt")) {
                return "ERROR_ACCESO_DENEGADO|Solo el personal administrativo puede registrar usuarios internos.";
            }
            // Uso: REGISTER_USUARIO|rol|id|nombre|correo|clave|extra1|extra2
            if (partes.length < 8) return "ERROR|Datos incompletos.";
            String nuevoReg = partes[1].trim() + ";" + partes[2].trim() + ";" + partes[3].trim() + ";"
                    + partes[4].trim().toLowerCase() + ";" + partes[5] + ";" + partes[6].trim() + ";" + partes[7].trim();
            return insertarUsuarioSiNoExiste(partes[2].trim(), partes[4].trim().toLowerCase(), nuevoReg);
        }

        private String insertarUsuarioSiNoExiste(String id, String correo, String registro) throws InterruptedException, IOException {
            if (!gestorBloqueos.adquirirEscritura("usuarios.txt")) {
                return "ERROR_TIMEOUT|Timeout adquiriendo escritura en usuarios.txt";
            }
            try {
                String contenido = leerArchivoDisco("usuarios.txt");
                for (String reg : contenido.split("\n")) {
                    if (reg.trim().isEmpty()) continue;
                    String[] c = reg.split(";", -1);
                    if (c.length >= 4 && (c[1].equalsIgnoreCase(id) || c[3].equalsIgnoreCase(correo))) {
                        return "ERROR|El ID o correo ya se encuentra registrado.";
                    }
                }
                String actualizado = contenido + (contenido.isEmpty() || contenido.endsWith("\n") ? "" : "\n") + registro + "\n";
                escribirArchivoDisco("usuarios.txt", actualizado);
                cacheShm.invalidar("usuarios.txt");
                return "OK|Usuario registrado";
            } finally {
                gestorBloqueos.liberarEscritura("usuarios.txt");
            }
        }

        private String manejarListFiles() {
            if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
            String[] archivos = directorioDatos.list((dir, name) -> name.endsWith(".txt"));
            if (archivos == null) return "OK|";
            return "OK|" + String.join(",", archivos);
        }

        private String manejarRead(String[] partes) throws InterruptedException, IOException {
            if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
            if (partes.length < 2) return "ERROR|Uso: READ|archivo.txt";
            String archivo = MatrizAcceso.sanitizarNombreArchivo(partes[1]);

            if (!matrizAcceso.puedeLeer(usuarioCorreo, usuarioRol, archivo)) {
                System.out.println("[ACL-DENIED] Lectura denegada a " + usuarioCorreo + " (" + usuarioRol + ") en " + archivo);
                return "ERROR_ACCESO_DENEGADO|No tienes permiso de LECTURA sobre " + archivo;
            }

            if (!gestorBloqueos.adquirirLectura(archivo)) {
                return "ERROR_TIMEOUT|El archivo está siendo escrito por otro cliente. Intente de nuevo.";
            }
            try {
                String desdeCache = cacheShm.obtener(archivo);
                if (desdeCache != null) {
                    return "OK|" + b64(desdeCache) + "|CACHE_HIT";
                }
                String desdeDisco = leerArchivoDisco(archivo);
                cacheShm.guardar(archivo, desdeDisco);
                return "OK|" + b64(desdeDisco) + "|CACHE_MISS";
            } finally {
                gestorBloqueos.liberarLectura(archivo);
            }
        }

        private String manejarWrite(String[] partes) throws InterruptedException, IOException {
            if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
            if (partes.length < 3) return "ERROR|Uso: WRITE|archivo.txt|base64";
            String archivo = MatrizAcceso.sanitizarNombreArchivo(partes[1]);
            String contenidoNuevo = unb64(partes[2]);

            if (!matrizAcceso.puedeEscribir(usuarioCorreo, usuarioRol, archivo)) {
                System.out.println("[ACL-DENIED] Escritura denegada a " + usuarioCorreo + " (" + usuarioRol + ") en " + archivo);
                return "ERROR_ACCESO_DENEGADO|No tienes permiso de ESCRITURA sobre " + archivo;
            }

            if (!gestorBloqueos.adquirirEscritura(archivo)) {
                return "ERROR_TIMEOUT|Timeout esperando bloqueo de escritura en " + archivo;
            }
            try {
                escribirArchivoDisco(archivo, contenidoNuevo);
                // Actualiza inmediatamente la región de memoria compartida
                cacheShm.guardar(archivo, contenidoNuevo);
                return "OK|Archivo guardado y caché actualizada.";
            } finally {
                gestorBloqueos.liberarEscritura(archivo);
            }
        }

        private String manejarAppendLine(String[] partes) throws InterruptedException, IOException {
            if (!estaAutenticado()) return "ERROR|Debe autenticarse primero.";
            if (partes.length < 3) return "ERROR|Uso: APPEND_LINE|archivo.txt|base64_linea";
            String archivo = MatrizAcceso.sanitizarNombreArchivo(partes[1]);
            String nuevaLinea = unb64(partes[2]).replace("\n", " ").trim();

            if (!matrizAcceso.puedeEscribir(usuarioCorreo, usuarioRol, archivo)) {
                System.out.println("[ACL-DENIED] Escritura (append) denegada a " + usuarioCorreo + " (" + usuarioRol + ") en " + archivo);
                return "ERROR_ACCESO_DENEGADO|No tienes permiso de ESCRITURA sobre " + archivo;
            }

            if (!gestorBloqueos.adquirirEscritura(archivo)) {
                return "ERROR_TIMEOUT|Timeout esperando bloqueo de escritura en " + archivo;
            }
            try {
                String actual = leerArchivoDisco(archivo);
                String actualizado = actual + (actual.isEmpty() || actual.endsWith("\n") ? "" : "\n") + nuevaLinea + "\n";
                escribirArchivoDisco(archivo, actualizado);
                cacheShm.guardar(archivo, actualizado);
                return "OK|Registro agregado y caché actualizada.";
            } finally {
                gestorBloqueos.liberarEscritura(archivo);
            }
        }
    }

    public static void main(String[] args) {
        try {
            ServidorArchivosConcurrente servidor = new ServidorArchivosConcurrente(PUERTO_POR_DEFECTO, "servidor_data");
            servidor.iniciar();
        } catch (IOException e) {
            System.err.println("No se pudo iniciar el servidor: " + e.getMessage());
        }
    }
}
