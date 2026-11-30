package co.edu.uniamazonia.superforo.test;

import co.edu.uniamazonia.superforo.mundo.*;
import java.io.File;

/**
 * Matriz de 8 Escenarios de Validación Funcional y Casos Límite.
 * Se ejecuta directamente en consola verificando cada requerimiento.
 * Universidad de la Amazonia - Lógica y Algoritmos II - 2026
 */
public class TestSuperForo {

    public static void main(String[] args) {
        System.out.println("======================================================================");
        System.out.println("   MATRIZ DE PRUEBAS FUNCIONALES Y CASOS LÍMITE - SUPERFORO V2.0");
        System.out.println("   Universidad de la Amazonia - Facultad de Ingeniería");
        System.out.println("======================================================================\n");

        int pruebasExitosas = 0;

        // PR-01: Flujo Normal - Registro válido
        try {
            SuperForo sf = new SuperForo("SuperForo Test");
            Estudiante e = new Estudiante("U10", "Carlos Ruiz", "c.ruiz@udla.edu.co", "12345", "Sistemas", 4);
            boolean r = sf.registrarUsuario(e);
            if (r && sf.buscarUsuario("U10") != null) {
                System.out.println("[PR-01] [Flujo Normal] Registro de usuario institucional: EXITOSO");
                pruebasExitosas++;
            } else {
                System.out.println("[PR-01] FALLÓ");
            }
        } catch (Exception ex) {
            System.out.println("[PR-01] ERROR: " + ex.getMessage());
        }

        // PR-02: Flujo Normal - Consulta existente
        try {
            SuperForo sf = new SuperForo("SuperForo Test");
            Estudiante e = new Estudiante("U11", "Ana Gómez", "a.gomez@udla.edu.co", "pass", "Biología", 2);
            sf.registrarUsuario(e);
            Usuario u = sf.buscarUsuario("U11");
            if (u != null && u.getNombre().equals("Ana Gómez")) {
                System.out.println("[PR-02] [Flujo Normal] Consulta de usuario existente: EXITOSO");
                pruebasExitosas++;
            } else {
                System.out.println("[PR-02] FALLÓ");
            }
        } catch (Exception ex) {
            System.out.println("[PR-02] ERROR: " + ex.getMessage());
        }

        // PR-03: Flujo Normal - Cálculo polimórfico de relevancia
        try {
            Docente doc = new Docente("D01", "Prof. Medina", "p.medina@udla.edu.co", "doc123", "Ingeniería", false);
            Estudiante est = new Estudiante("E01", "Pedro", "p.perez@udla.edu.co", "1234", "Sistemas", 5);

            Pregunta preg = new Pregunta("P01", "Duda POO", "Contenido", "Académico", "2026-11-20", est);
            Comentario com1 = new Comentario("C01", "Usa herencia", "2026-11-20", doc);
            preg.agregarComentario(com1);
            preg.marcarResuelta("C01"); // base: 10 + (1*2.5) + 15 = 27.5

            Administrativo adm = new Administrativo("AD1", "Laura Gómez", "l.gomez@udla.edu.co", "adm123", "Administración La Chaira", "Auxiliar");
            AvisoOficial av = new AvisoOficial("A01", "Aviso Paro", "Detalle", "Oficial", "2026-11-20", adm, "Decanatura", 10);
            // 50 + (10*1.5) + 0 = 65.0

            if (preg.calcularRelevancia() == 27.5 && av.calcularRelevancia() == 65.0) {
                System.out.println("[PR-03] [Flujo Normal] Cálculo polimórfico (@Override): EXITOSO (Pregunta=27.5, Aviso=65.0)");
                pruebasExitosas++;
            } else {
                System.out.println("[PR-03] FALLÓ: Valores no coinciden");
            }
        } catch (Exception ex) {
            System.out.println("[PR-03] ERROR: " + ex.getMessage());
        }

        // PR-04: Flujo Normal - Generación de reporte y persistencia en data/
        try {
            SuperForo sf = new SuperForo("SuperForo Test");
            Docente d = new Docente("D02", "Docente 2", "doc2@udla.edu.co", "1234", "Ingeniería", false);
            sf.registrarUsuario(d);
            Comunidad c = new Comunidad("C01", "Sistemas", "Desc");
            sf.crearComunidad(c);
            String ruta = "data/test_reporte.txt";
            String reporte = sf.generarReporteConsolidado(ruta);
            File f = new File(ruta);
            if (f.exists() && f.length() > 0 && reporte.contains("=== REPORTE CONSOLIDADO")) {
                System.out.println("[PR-04] [Flujo Normal] Persistencia y generación de reporte plano: EXITOSO");
                pruebasExitosas++;
            } else {
                System.out.println("[PR-04] FALLÓ");
            }
        } catch (Exception ex) {
            System.out.println("[PR-04] ERROR: " + ex.getMessage());
        }

        // PR-05: Caso Límite - Clave duplicada (ID repetido)
        try {
            SuperForo sf = new SuperForo("SuperForo Test");
            Estudiante e1 = new Estudiante("U20", "Est 1", "est1@udla.edu.co", "1234", "Sistemas", 1);
            Estudiante e2 = new Estudiante("U20", "Est 2 (Duplicado)", "est2@udla.edu.co", "1234", "Sistemas", 1);
            sf.registrarUsuario(e1);
            boolean r2 = sf.registrarUsuario(e2);
            if (!r2 && sf.getUsuarios().size() == 1) {
                System.out.println("[PR-05] [Caso Límite] Rechazo de ID duplicado sin sobrescribir: EXITOSO");
                pruebasExitosas++;
            } else {
                System.out.println("[PR-05] FALLÓ");
            }
        } catch (Exception ex) {
            System.out.println("[PR-05] ERROR: " + ex.getMessage());
        }

        // PR-06: Caso Límite - Dato inválido (captura try-catch / throw)
        try {
            // Correo no institucional
            new Estudiante("U99", "Invalido", "correo@gmail.com", "1234", "Sistemas", 1);
            System.out.println("[PR-06] FALLÓ (Debió lanzar excepción)");
        } catch (IllegalArgumentException ex) {
            // Regla de permisos: un estudiante o un docente no pueden emitir avisos oficiales
            try {
                Estudiante est = new Estudiante("U98", "Sin permiso", "sin.permiso@udla.edu.co", "1234", "Sistemas", 2);
                Docente doc = new Docente("D98", "Docente", "doc98@udla.edu.co", "1234", "Ingeniería", true);
                boolean estRechazado = false;
                boolean docRechazado = false;
                try {
                    new AvisoOficial("A98", "Aviso", "Texto", "Oficial", "2026-11-20", est, "Decanatura", 5);
                } catch (IllegalArgumentException e1) {
                    estRechazado = true;
                }
                try {
                    new AvisoOficial("A99", "Aviso", "Texto", "Oficial", "2026-11-20", doc, "Decanatura", 5);
                } catch (IllegalArgumentException e2) {
                    docRechazado = true;
                }
                if (estRechazado && docRechazado) {
                    System.out.println("[PR-06] [Caso Límite] Validación defensiva (correo no @udla.edu.co y aviso oficial solo para administrativos): EXITOSO -> " + ex.getMessage());
                    pruebasExitosas++;
                } else {
                    System.out.println("[PR-06] FALLÓ: un usuario no administrativo pudo emitir un aviso oficial");
                }
            } catch (Exception e3) {
                System.out.println("[PR-06] ERROR: " + e3.getMessage());
            }
        }

        // PR-07: Caso Límite - Inexistente (búsqueda de objeto no registrado)
        try {
            SuperForo sf = new SuperForo("SuperForo Test");
            Usuario u = sf.buscarUsuario("ID_NO_EXISTE");
            Comunidad com = new Comunidad("C99", "Pruebas", "Desc");
            Publicacion p = com.buscarPublicacion("PUB_NO_EXISTE");
            if (u == null && p == null) {
                System.out.println("[PR-07] [Caso Límite] Búsqueda de elemento inexistente (retorna null sin NullPointerException): EXITOSO");
                pruebasExitosas++;
            } else {
                System.out.println("[PR-07] FALLÓ");
            }
        } catch (Exception ex) {
            System.out.println("[PR-07] ERROR: " + ex.getMessage());
        }

        // PR-08: Caso Límite - Colección Vacía (calcular promedio sin dividir por cero)
        try {
            Comunidad comVacia = new Comunidad("C00", "Comunidad Nueva", "Sin posts");
            double prom = comVacia.calcularPromedioRelevancia();
            if (prom == 0.0) {
                System.out.println("[PR-08] [Caso Límite] Promedio en colección vacía (evita división por cero, retorna 0.0): EXITOSO");
                pruebasExitosas++;
            } else {
                System.out.println("[PR-08] FALLÓ");
            }
        } catch (Exception ex) {
            System.out.println("[PR-08] ERROR: " + ex.getMessage());
        }

        System.out.println("\n----------------------------------------------------------------------");
        System.out.println("TOTAL DE PRUEBAS SUPERADAS: " + pruebasExitosas + " / 8");
        System.out.println("----------------------------------------------------------------------");
    }
}
