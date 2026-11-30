package co.edu.uniamazonia.superforo.mundo;

public class Estudiante extends Usuario {
    private String programaAcademico;
    private int semestre;

    public Estudiante(String idUsuario, String nombre, String correoInstitucional, String contrasena, String programaAcademico, int semestre) {
        super(idUsuario, nombre, correoInstitucional, contrasena);
        if (programaAcademico == null || programaAcademico.trim().isEmpty()) {
            throw new IllegalArgumentException("El programa académico no puede estar vacío.");
        }
        if (semestre < 1 || semestre > 12) {
            throw new IllegalArgumentException("El semestre debe estar en el rango de 1 a 12.");
        }
        this.programaAcademico = programaAcademico.trim();
        this.semestre = semestre;
    }

    @Override
    public int obtenerNivelPrivilegio() {
        return 1;
    }

    @Override
    public void mostrarInformacion() {
        System.out.println("[Estudiante] " + getNombre() + " | Programa: " + programaAcademico + " | Semestre: " + semestre);
    }

    public String getProgramaAcademico() { return programaAcademico; }
    public int getSemestre() { return semestre; }
}
