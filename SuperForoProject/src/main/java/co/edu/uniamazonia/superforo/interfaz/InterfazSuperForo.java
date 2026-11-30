package co.edu.uniamazonia.superforo.interfaz;

import co.edu.uniamazonia.superforo.mundo.*;
import java.util.Scanner;

public class InterfazSuperForo {
    private SuperForo sistema;
    private Scanner scanner;

    public InterfazSuperForo() {
        this.sistema = new SuperForo("SuperForo Uniamazonia");
        this.scanner = new Scanner(System.in);
        cargarDatosIniciales();
    }

    private void cargarDatosIniciales() {
        Usuario est = new Estudiante("U01", "Dehyvar Valderrama", "dehy.valderrama@udla.edu.co", "1234", "Ingeniería de Sistemas", 3);
        Usuario doc = new Docente("U02", "Yuber Castro", "yu.castro@udla.edu.co", "admin123", "Ingeniería", true);
        sistema.registrarUsuario(est);
        sistema.registrarUsuario(doc);
        Usuario adm = new Administrativo("U05", "Laura Gómez", "laura.gomez@udla.edu.co", "chaira123", "Administración La Chaira", "Auxiliar administrativo");
        sistema.registrarUsuario(adm);

        Comunidad comSis = new Comunidad("COM-01", "Ingeniería de Sistemas", "Foro académico y técnico del programa");
        sistema.crearComunidad(comSis);

        Pregunta p1 = new Pregunta("PUB-01", "¿Cómo configurar JavaFX en NetBeans?", "Tengo dudas con el SDK.", "Académico", "2026-11-19", est);
        AvisoOficial a1 = new AvisoOficial("PUB-02", "Sustentación Entregable Final", "Recordatorio de entrega UML v2.0", "Convocatoria", "2026-11-19", adm, "Facultad de Ingeniería", 7);

        comSis.agregarPublicacion(p1);
        comSis.agregarPublicacion(a1);
    }

    public void iniciarMenu() {
        int opcion = -1;
        while (opcion != 0) {
            System.out.println("\n--- SUPERFORO UNIVERSIDAD DE LA AMAZONIA ---");
            System.out.println("1. Registrar nuevo estudiante");
            System.out.println("2. Listar publicaciones y relevancia polimórfica");
            System.out.println("3. Generar reporte consolidado (.txt)");
            System.out.println("0. Salir");
            System.out.print("Seleccione una opción: ");
            try {
                opcion = Integer.parseInt(scanner.nextLine());
                switch (opcion) {
                    case 1:
                        registrarEstudianteConsola();
                        break;
                    case 2:
                        listarPublicaciones();
                        break;
                    case 3:
                        String rep = sistema.generarReporteConsolidado("data/reporte_superforo.txt");
                        System.out.println(rep);
                        break;
                    case 0:
                        System.out.println("Cerrando SuperForo...");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Error: Debe ingresar un número entero válido.");
            } catch (IllegalArgumentException e) {
                System.out.println("Validación de negocio: " + e.getMessage());
            }
        }
    }

    private void registrarEstudianteConsola() {
        System.out.print("ID Usuario: ");
        String id = scanner.nextLine();
        System.out.print("Nombre completo: ");
        String nombre = scanner.nextLine();
        System.out.print("Correo (@udla.edu.co): ");
        String correo = scanner.nextLine();
        System.out.print("Contraseña: ");
        String clave = scanner.nextLine();
        System.out.print("Programa académico: ");
        String programa = scanner.nextLine();
        System.out.print("Semestre (1-12): ");
        int semestre = Integer.parseInt(scanner.nextLine());

        Estudiante nuevo = new Estudiante(id, nombre, correo, clave, programa, semestre);
        if (sistema.registrarUsuario(nuevo)) {
            System.out.println("Estudiante registrado exitosamente.");
        } else {
            System.out.println("Error: El ID o correo ya se encuentra registrado.");
        }
    }

    private void listarPublicaciones() {
        for (Comunidad c : sistema.getComunidades()) {
            System.out.println("\nComunidad: " + c.getNombre() + " (Relevancia promedio: " + c.calcularPromedioRelevancia() + ")");
            for (Publicacion p : c.getPublicaciones()) {
                if (p.isActiva()) {
                    System.out.println(" - [" + p.getIdPublicacion() + "] " + p.getTitulo() + " | Autor: " + p.getAutor().getNombre() + " | Relevancia: " + p.calcularRelevancia());
                }
            }
        }
    }

    public static void main(String[] args) {
        new InterfazSuperForo().iniciarMenu();
    }
}
