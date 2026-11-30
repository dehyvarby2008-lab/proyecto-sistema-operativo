package co.edu.uniamazonia.superforo.cliente;

import co.edu.uniamazonia.superforo.mundo.*;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Cliente TCP que conecta la interfaz gráfica de SuperForo con el ServidorArchivosConcurrente.
 */
public class ClienteServidorArchivos {
    private final String host;
    private final int puerto;
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Usuario usuarioAutenticado;

    public ClienteServidorArchivos(String host, int puerto) {
        this.host = host;
        this.puerto = puerto;
    }

    public void conectar() throws IOException {
        if (socket == null || socket.isClosed()) {
            socket = new Socket(host, puerto);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }
    }

    public synchronized String enviarComando(String comando) throws IOException {
        conectar();
        out.println(comando);
        String resp = in.readLine();
        if (resp == null) {
            throw new IOException("El servidor cerró la conexión.");
        }
        return resp;
    }

    public Usuario autenticar(String correo, String clave) throws IOException {
        String resp = enviarComando("AUTH|" + correo + "|" + clave);
        if (resp.startsWith("OK|")) {
            String reg = resp.substring(3);
            this.usuarioAutenticado = parsearUsuario(reg, clave);
            return this.usuarioAutenticado;
        }
        return null;
    }

    public String registrarEstudiante(String id, String nombre, String correo, String clave, String programa, int semestre) throws IOException {
        String resp = enviarComando("REGISTER_ESTUDIANTE|" + id + "|" + nombre + "|" + correo + "|" + clave + "|" + programa + "|" + semestre);
        if (resp.startsWith("OK|")) return "OK";
        return extraerMensajeError(resp);
    }

    public String registrarUsuarioAdmin(String rol, String id, String nombre, String correo, String clave, String extra1, String extra2) throws IOException {
        String resp = enviarComando("REGISTER_USUARIO|" + rol + "|" + id + "|" + nombre + "|" + correo + "|" + clave + "|" + extra1 + "|" + extra2);
        if (resp.startsWith("OK|")) return "OK";
        return extraerMensajeError(resp);
    }

    public String leerArchivo(String nombreArchivo) throws IOException {
        String resp = enviarComando("READ|" + nombreArchivo);
        if (resp.startsWith("OK|")) {
            String[] p = resp.split("\\|", 3);
            return unb64(p[1]);
        }
        throw new IOException(extraerMensajeError(resp));
    }

    public String leerArchivoConEstadoCache(String nombreArchivo) throws IOException {
        String resp = enviarComando("READ|" + nombreArchivo);
        if (resp.startsWith("OK|")) {
            String[] p = resp.split("\\|", 3);
            String estado = p.length >= 3 ? p[2] : "";
            return "[" + estado + "]\n" + unb64(p[1]);
        }
        throw new IOException(extraerMensajeError(resp));
    }

    public void escribirArchivo(String nombreArchivo, String contenido) throws IOException {
        String resp = enviarComando("WRITE|" + nombreArchivo + "|" + b64(contenido));
        if (!resp.startsWith("OK|")) {
            throw new IOException(extraerMensajeError(resp));
        }
    }

    public void agregarLinea(String nombreArchivo, String linea) throws IOException {
        String resp = enviarComando("APPEND_LINE|" + nombreArchivo + "|" + b64(linea));
        if (!resp.startsWith("OK|")) {
            throw new IOException(extraerMensajeError(resp));
        }
    }

    public String obtenerStatsCache() throws IOException {
        String resp = enviarComando("CACHE_STATS");
        if (resp.startsWith("OK|")) return unb64(resp.substring(3));
        throw new IOException(extraerMensajeError(resp));
    }

    public String obtenerInfoAcl() throws IOException {
        String resp = enviarComando("ACL_INFO");
        if (resp.startsWith("OK|")) return unb64(resp.substring(3));
        throw new IOException(extraerMensajeError(resp));
    }

    public String[] listarArchivos() throws IOException {
        String resp = enviarComando("LIST_FILES");
        if (resp.startsWith("OK|")) {
            String lista = resp.substring(3);
            return lista.isEmpty() ? new String[0] : lista.split(",");
        }
        throw new IOException(extraerMensajeError(resp));
    }

    /**
     * Sincroniza el modelo SuperForo en memoria leyendo los archivos .txt desde el servidor.
     */
    public SuperForo sincronizarModeloDesdeServidor() throws IOException {
        SuperForo sistema = new SuperForo("SuperForo Uniamazonia (Sincronizado)");
        Map<String, Usuario> mapaUsuarios = new HashMap<>();

        // 1. Cargar usuarios para resolver autores
        String respUsers = enviarComando("GET_USERS");
        if (respUsers.startsWith("OK|")) {
            String datosUsers = unb64(respUsers.substring(3));
            for (String linea : datosUsers.split("\n")) {
                if (linea.trim().isEmpty()) continue;
                try {
                    Usuario u = parsearUsuario(linea, "****");
                    if (u != null) {
                        sistema.registrarUsuario(u);
                        mapaUsuarios.put(u.getCorreoInstitucional().toLowerCase(), u);
                    }
                } catch (Exception ignored) {}
            }
        }

        // 2. Crear comunidades base
        Comunidad c1 = new Comunidad("COM-01", "Ingeniería de Sistemas", "Discusiones académicas y proyectos de software");
        Comunidad c2 = new Comunidad("COM-02", "Semillero de Investigación", "Proyectos de IA y desarrollo regional");
        Comunidad c3 = new Comunidad("COM-03", "Bienestar Universitario", "Actividades deportivas y culturales");
        sistema.crearComunidad(c1);
        sistema.crearComunidad(c2);
        sistema.crearComunidad(c3);

        // 3. Cargar publicaciones de cada comunidad desde su archivo .txt
        for (Comunidad com : sistema.getComunidades()) {
            String archivoCom = "comunidad_" + com.getIdComunidad() + ".txt";
            try {
                String contenido = leerArchivo(archivoCom);
                cargarRegistrosEnComunidad(contenido, com, mapaUsuarios, null);
            } catch (IOException ignored) {}
        }

        // 4. Cargar avisos oficiales desde avisos_oficiales.txt
        try {
            String avisos = leerArchivo("avisos_oficiales.txt");
            cargarRegistrosEnComunidad(avisos, null, mapaUsuarios, sistema);
        } catch (IOException ignored) {}

        return sistema;
    }

    private void cargarRegistrosEnComunidad(String contenido, Comunidad comFija, Map<String, Usuario> usuarios, SuperForo sistema) {
        if (contenido == null || contenido.isEmpty()) return;
        Map<String, Publicacion> pubsPorId = new HashMap<>();

        for (String linea : contenido.split("\n")) {
            if (linea.trim().isEmpty()) continue;
            String[] p = linea.split(";", -1);
            String tipo = p[0];
            if ("PREGUNTA".equals(tipo) && p.length >= 8 && comFija != null) {
                Usuario autor = obtenerAutor(usuarios, p[6], false);
                Pregunta preg = new Pregunta(p[1], unb64(p[2]), unb64(p[3]), p[4], p[5], autor);
                comFija.agregarPublicacion(preg);
                pubsPorId.put(preg.getIdPublicacion(), preg);
            } else if ("AVISO".equals(tipo) && p.length >= 10 && sistema != null) {
                Comunidad destino = sistema.buscarComunidad(p[2]);
                if (destino != null) {
                    Usuario autor = obtenerAutor(usuarios, p[7], true);
                    int vigencia = Integer.parseInt(p[9]);
                    AvisoOficial av = new AvisoOficial(p[1], unb64(p[3]), unb64(p[4]), p[5], p[6], autor, unb64(p[8]), vigencia);
                    destino.agregarPublicacion(av);
                    pubsPorId.put(av.getIdPublicacion(), av);
                }
            }
        }

        // Segunda pasada para comentarios
        for (String linea : contenido.split("\n")) {
            if (linea.trim().isEmpty()) continue;
            String[] p = linea.split(";", -1);
            if ("COMENTARIO".equals(p[0]) && p.length >= 7) {
                Publicacion pub = pubsPorId.get(p[1]);
                if (pub != null) {
                    Usuario autor = obtenerAutor(usuarios, p[5], false);
                    Comentario c = new Comentario(p[2], unb64(p[3]), p[4], autor);
                    if (pub.agregarComentario(c) && Boolean.parseBoolean(p[6]) && pub instanceof Pregunta) {
                        ((Pregunta) pub).marcarResuelta(c.getIdComentario());
                    }
                }
            }
        }
    }

    private Usuario obtenerAutor(Map<String, Usuario> usuarios, String correo, boolean forzarAdmin) {
        Usuario u = usuarios.get(correo.toLowerCase());
        if (u != null && (!forzarAdmin || u instanceof Administrativo)) {
            return u;
        }
        if (forzarAdmin) {
            return new Administrativo("U-ADM", "Personal Administrativo", correo, "****", "Uniamazonia", "Administrativo");
        }
        return new Estudiante("U-EXT", correo.split("@")[0], correo, "****", "Ingeniería de Sistemas", 1);
    }

    private Usuario parsearUsuario(String reg, String claveReal) {
        String[] c = reg.split(";", -1);
        if (c.length < 7) return null;
        String rol = c[0].trim();
        String clave = (claveReal != null && !claveReal.equals("****")) ? claveReal : c[4];
        if ("Estudiante".equalsIgnoreCase(rol)) {
            return new Estudiante(c[1], c[2], c[3], clave, c[5], Integer.parseInt(c[6].trim()));
        } else if ("Docente".equalsIgnoreCase(rol)) {
            return new Docente(c[1], c[2], c[3], clave, c[5], Boolean.parseBoolean(c[6].trim()));
        } else if ("Administrativo".equalsIgnoreCase(rol)) {
            return new Administrativo(c[1], c[2], c[3], clave, c[5], c[6]);
        }
        return null;
    }

    public static String serializarPregunta(Pregunta p) {
        return "PREGUNTA;" + p.getIdPublicacion() + ";" + b64(p.getTitulo()) + ";" + b64(p.getContenido())
                + ";" + p.getCategoria() + ";" + p.getFecha() + ";" + p.getAutor().getCorreoInstitucional() + ";" + p.isResuelta();
    }

    public static String serializarAviso(AvisoOficial a, String idComunidad) {
        return "AVISO;" + a.getIdPublicacion() + ";" + idComunidad + ";" + b64(a.getTitulo()) + ";" + b64(a.getContenido())
                + ";" + a.getCategoria() + ";" + a.getFecha() + ";" + a.getAutor().getCorreoInstitucional()
                + ";" + b64(a.getDependenciaEmisora()) + ";" + a.getDiasVigencia();
    }

    public static String serializarComentario(String idPub, Comentario c) {
        return "COMENTARIO;" + idPub + ";" + c.getIdComentario() + ";" + b64(c.getContenido())
                + ";" + c.getFecha() + ";" + c.getAutor().getCorreoInstitucional() + ";" + c.isEsSolucion();
    }

    public void cerrar() {
        try {
            if (socket != null && !socket.isClosed()) {
                out.println("QUIT");
                socket.close();
            }
        } catch (IOException ignored) {}
    }

    public Usuario getUsuarioAutenticado() {
        return usuarioAutenticado;
    }

    private String extraerMensajeError(String resp) {
        int idx = resp.indexOf('|');
        return idx >= 0 ? resp.substring(idx + 1) : resp;
    }

    private static String b64(String texto) {
        return Base64.getEncoder().encodeToString((texto == null ? "" : texto).getBytes(StandardCharsets.UTF_8));
    }

    private static String unb64(String b64Texto) {
        if (b64Texto == null || b64Texto.isEmpty()) return "";
        return new String(Base64.getDecoder().decode(b64Texto), StandardCharsets.UTF_8);
    }
}
