package co.edu.uniamazonia.superforo.mundo;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;

public class SuperForo {
    private String nombrePlataforma;
    private ArrayList<Usuario> usuarios;
    private ArrayList<Comunidad> comunidades;

    public SuperForo(String nombrePlataforma) {
        this.nombrePlataforma = nombrePlataforma;
        this.usuarios = new ArrayList<>();
        this.comunidades = new ArrayList<>();
    }

    public Usuario buscarUsuario(String id) {
        for (Usuario u : this.usuarios) {
            if (u.getIdUsuario().equalsIgnoreCase(id)) {
                return u;
            }
        }
        return null;
    }

    public boolean registrarUsuario(Usuario u) {
        if (u == null || buscarUsuario(u.getIdUsuario()) != null) {
            return false;
        }
        for (Usuario existente : this.usuarios) {
            if (existente.getCorreoInstitucional().equalsIgnoreCase(u.getCorreoInstitucional())) {
                return false;
            }
        }
        this.usuarios.add(u);
        return true;
    }

    public Usuario autenticarUsuario(String correo, String clave) {
        for (Usuario u : this.usuarios) {
            if (u.getCorreoInstitucional().equalsIgnoreCase(correo) && u.autenticar(clave)) {
                return u;
            }
        }
        return null;
    }

    public Comunidad buscarComunidad(String id) {
        for (Comunidad c : this.comunidades) {
            if (c.getIdComunidad().equalsIgnoreCase(id)) {
                return c;
            }
        }
        return null;
    }

    public boolean crearComunidad(Comunidad c) {
        if (c == null || buscarComunidad(c.getIdComunidad()) != null) {
            return false;
        }
        this.comunidades.add(c);
        return true;
    }

    public String generarReporteConsolidado(String rutaArchivo) {
        int totalPublicaciones = 0;
        int totalPreguntasResueltas = 0;
        int totalAvisos = 0;
        for (Comunidad c : this.comunidades) {
            for (Publicacion p : c.getPublicaciones()) {
                if (p.isActiva()) {
                    totalPublicaciones++;
                    if (p instanceof Pregunta && ((Pregunta) p).isResuelta()) {
                        totalPreguntasResueltas++;
                    } else if (p instanceof AvisoOficial) {
                        totalAvisos++;
                    }
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("=== REPORTE CONSOLIDADO: ").append(nombrePlataforma).append(" ===\n");
        sb.append("Usuarios institucionales registrados: ").append(usuarios.size()).append("\n");
        sb.append("Comunidades temáticas activas: ").append(comunidades.size()).append("\n");
        sb.append("Publicaciones activas totales: ").append(totalPublicaciones).append("\n");
        sb.append("Preguntas resueltas: ").append(totalPreguntasResueltas).append("\n");
        sb.append("Avisos oficiales vigentes: ").append(totalAvisos).append("\n");

        if (rutaArchivo != null && !rutaArchivo.trim().isEmpty()) {
            try {
                File archivo = new File(rutaArchivo);
                if (archivo.getParentFile() != null) {
                    archivo.getParentFile().mkdirs();
                }
                try (PrintWriter pw = new PrintWriter(new FileWriter(archivo))) {
                    pw.print(sb.toString());
                }
            } catch (IOException e) {
                throw new RuntimeException("Error al escribir el reporte en disco: " + e.getMessage());
            }
        }
        return sb.toString();
    }

    public String getNombrePlataforma() { return nombrePlataforma; }
    public ArrayList<Usuario> getUsuarios() { return usuarios; }
    public ArrayList<Comunidad> getComunidades() { return comunidades; }
}
