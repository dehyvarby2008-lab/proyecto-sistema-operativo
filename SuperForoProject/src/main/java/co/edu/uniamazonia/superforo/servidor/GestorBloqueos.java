package co.edu.uniamazonia.superforo.servidor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Gestor de Sincronización (Lectores y Escritores) y Prevención de Deadlocks.
 * - Usa ReentrantReadWriteLock en modo justo (fair = true) por cada archivo.
 * - Múltiples lectores pueden leer simultáneamente.
 * - Un escritor bloquea de forma exclusiva lecturas y escrituras sobre ese archivo.
 * - Prevención de interbloqueos (deadlocks):
 *   1) Adquisición con timeout (tryLock) en lugar de espera infinita.
 *   2) Ordenamiento lexicográfico si se requieren múltiples archivos.
 *   3) Registro de locks por hilo para liberación garantizada ante caídas abruptas.
 */
public class GestorBloqueos {
    private static final long TIMEOUT_SEGUNDOS = 5L;

    private final Map<String, ReentrantReadWriteLock> locksPorArchivo = new ConcurrentHashMap<>();
    private final Map<Long, List<LockActivo>> locksPorHilo = new ConcurrentHashMap<>();

    private static class LockActivo {
        final String archivo;
        final boolean esEscritura;

        LockActivo(String archivo, boolean esEscritura) {
            this.archivo = archivo;
            this.esEscritura = esEscritura;
        }
    }

    private ReentrantReadWriteLock obtenerLock(String archivo) {
        // fair = true evita inanición (starvation) de escritores o lectores
        return locksPorArchivo.computeIfAbsent(archivo, k -> new ReentrantReadWriteLock(true));
    }

    public boolean adquirirLectura(String archivo) throws InterruptedException {
        ReentrantReadWriteLock rw = obtenerLock(archivo);
        boolean adquirido = rw.readLock().tryLock(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        if (adquirido) {
            registrarLockHilo(archivo, false);
            System.out.println("[LOCK-READ]  Hilo #" + Thread.currentThread().getId() + " leyendo -> " + archivo);
        }
        return adquirido;
    }

    public void liberarLectura(String archivo) {
        ReentrantReadWriteLock rw = obtenerLock(archivo);
        try {
            rw.readLock().unlock();
            System.out.println("[UNLOCK-READ] Hilo #" + Thread.currentThread().getId() + " liberó lectura -> " + archivo);
        } catch (IllegalMonitorStateException ignored) {
        } finally {
            removerLockHilo(archivo, false);
        }
    }

    public boolean adquirirEscritura(String archivo) throws InterruptedException {
        ReentrantReadWriteLock rw = obtenerLock(archivo);
        boolean adquirido = rw.writeLock().tryLock(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        if (adquirido) {
            registrarLockHilo(archivo, true);
            System.out.println("[LOCK-WRITE] Hilo #" + Thread.currentThread().getId() + " escribiendo (exclusivo) -> " + archivo);
        }
        return adquirido;
    }

    public void liberarEscritura(String archivo) {
        ReentrantReadWriteLock rw = obtenerLock(archivo);
        try {
            rw.writeLock().unlock();
            System.out.println("[UNLOCK-WRITE] Hilo #" + Thread.currentThread().getId() + " liberó escritura -> " + archivo);
        } catch (IllegalMonitorStateException ignored) {
        } finally {
            removerLockHilo(archivo, true);
        }
    }

    /**
     * Ordena alfabéticamente una lista de archivos para prevenir esperas circulares (Coffman).
     */
    public List<String> ordenarRecursosSinDeadlock(List<String> archivos) {
        List<String> ordenados = new ArrayList<>(archivos);
        Collections.sort(ordenados);
        return ordenados;
    }

    private void registrarLockHilo(String archivo, boolean esEscritura) {
        long tid = Thread.currentThread().getId();
        locksPorHilo.computeIfAbsent(tid, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(new LockActivo(archivo, esEscritura));
    }

    private void removerLockHilo(String archivo, boolean esEscritura) {
        long tid = Thread.currentThread().getId();
        List<LockActivo> lista = locksPorHilo.get(tid);
        if (lista != null) {
            synchronized (lista) {
                for (int i = lista.size() - 1; i >= 0; i--) {
                    LockActivo la = lista.get(i);
                    if (la.archivo.equals(archivo) && la.esEscritura == esEscritura) {
                        lista.remove(i);
                        break;
                    }
                }
            }
        }
    }

    /**
     * Libera cualquier bloqueo que haya quedado abierto si un cliente se desconecta bruscamente.
     */
    public void liberarTodosLosLocksDelHiloActual() {
        long tid = Thread.currentThread().getId();
        List<LockActivo> lista = locksPorHilo.remove(tid);
        if (lista == null) return;
        synchronized (lista) {
            for (int i = lista.size() - 1; i >= 0; i--) {
                LockActivo la = lista.get(i);
                ReentrantReadWriteLock rw = locksPorArchivo.get(la.archivo);
                if (rw != null) {
                    try {
                        if (la.esEscritura && rw.isWriteLockedByCurrentThread()) {
                            rw.writeLock().unlock();
                        } else if (!la.esEscritura) {
                            rw.readLock().unlock();
                        }
                    } catch (IllegalMonitorStateException ignored) {}
                }
            }
        }
    }
}
