package co.edu.uniamazonia.superforo.mundo;

/**
 * Interfaz Moderacion
 * Contrato que debe implementar cualquier entidad capaz de moderar contenido.
 * Universidad de la Amazonia — Lógica y Algoritmos II — 2026
 */
public interface Moderacion {

    /**
     * Verifica que el contenido cumpla las normas de convivencia.
     * @param contenido texto a verificar
     * @return true si cumple las normas, false si viola alguna.
     */
    boolean verificarNormas(String contenido);

    /**
     * Inactiva una publicación por infracción a las normas.
     * @param motivo descripción de la infracción.
     */
    void inactivarPorInfraccion(String motivo);
}
