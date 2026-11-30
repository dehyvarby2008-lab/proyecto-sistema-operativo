package co.edu.uniamazonia.superforo.servidor;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Caché por Memoria Compartida usando MappedByteBuffer (llamada al sistema mmap).
 * Mantiene en una región de memoria compartida los archivos de texto más consultados
 * para evitar lecturas repetitivas al disco duro.
 */
public class CacheMemoriaCompartida {
    private static final int MAX_SLOTS = 8;
    private static final int TAMANO_SLOT_BYTES = 128 * 1024; // 128 KB por archivo en caché
    private static final int TAMANO_TOTAL_SHM = MAX_SLOTS * TAMANO_SLOT_BYTES;

    private final MappedByteBuffer regionCompartida;
    private final Map<String, SlotInfo> indiceSlots = new ConcurrentHashMap<>();
    private final AtomicInteger cacheHits = new AtomicInteger(0);
    private final AtomicInteger cacheMisses = new AtomicInteger(0);
    private int siguienteSlotLibre = 0;

    private static class SlotInfo {
        final int indiceSlot;
        int longitudBytes;
        int accesos;

        SlotInfo(int indiceSlot, int longitudBytes) {
            this.indiceSlot = indiceSlot;
            this.longitudBytes = longitudBytes;
            this.accesos = 1;
        }
    }

    public CacheMemoriaCompartida(File directorioDatos) throws IOException {
        if (!directorioDatos.exists()) {
            directorioDatos.mkdirs();
        }
        File archivoShm = new File(directorioDatos, ".shm_cache.bin");
        try (RandomAccessFile raf = new RandomAccessFile(archivoShm, "rw");
             FileChannel canal = raf.getChannel()) {
            raf.setLength(TAMANO_TOTAL_SHM);
            // Mapeo directo a memoria compartida del SO (System Call: mmap)
            this.regionCompartida = canal.map(FileChannel.MapMode.READ_WRITE, 0, TAMANO_TOTAL_SHM);
        }
        System.out.println("[SHM-CACHE] Región de memoria compartida inicializada (" + (TAMANO_TOTAL_SHM / 1024) + " KB) en " + archivoShm.getAbsolutePath());
    }

    /**
     * Consulta un archivo en la caché de memoria compartida.
     * @return El contenido en UTF-8 si está en caché (HIT), o null si no está (MISS).
     */
    public synchronized String obtener(String nombreArchivo) {
        SlotInfo info = indiceSlots.get(nombreArchivo);
        if (info == null) {
            cacheMisses.incrementAndGet();
            return null;
        }
        byte[] buffer = new byte[info.longitudBytes];
        int offset = info.indiceSlot * TAMANO_SLOT_BYTES;
        regionCompartida.position(offset);
        regionCompartida.get(buffer, 0, info.longitudBytes);
        info.accesos++;
        cacheHits.incrementAndGet();
        return new String(buffer, StandardCharsets.UTF_8);
    }

    /**
     * Almacena o actualiza un archivo en la región de memoria compartida.
     */
    public synchronized void guardar(String nombreArchivo, String contenido) {
        byte[] datos = contenido.getBytes(StandardCharsets.UTF_8);
        if (datos.length > TAMANO_SLOT_BYTES) {
            // Si excede el tamaño de un slot, no se almacena en caché
            indiceSlots.remove(nombreArchivo);
            return;
        }

        SlotInfo info = indiceSlots.get(nombreArchivo);
        int slotAsignado;
        if (info != null) {
            slotAsignado = info.indiceSlot;
            info.longitudBytes = datos.length;
            info.accesos++;
        } else {
            if (siguienteSlotLibre < MAX_SLOTS) {
                slotAsignado = siguienteSlotLibre++;
            } else {
                // Reemplazo LFU: expulsa el archivo menos consultado
                slotAsignado = expulsarMenosUsado();
            }
            indiceSlots.put(nombreArchivo, new SlotInfo(slotAsignado, datos.length));
        }

        int offset = slotAsignado * TAMANO_SLOT_BYTES;
        regionCompartida.position(offset);
        regionCompartida.put(datos);
    }

    /**
     * Invalida la entrada de caché cuando un archivo es modificado o eliminado.
     */
    public synchronized void invalidar(String nombreArchivo) {
        indiceSlots.remove(nombreArchivo);
    }

    private int expulsarMenosUsado() {
        String claveMin = null;
        int minAccesos = Integer.MAX_VALUE;
        int slotLiberado = 0;
        for (Map.Entry<String, SlotInfo> entry : indiceSlots.entrySet()) {
            if (entry.getValue().accesos < minAccesos) {
                minAccesos = entry.getValue().accesos;
                claveMin = entry.getKey();
                slotLiberado = entry.getValue().indiceSlot;
            }
        }
        if (claveMin != null) {
            indiceSlots.remove(claveMin);
        }
        return slotLiberado;
    }

    public synchronized String obtenerEstadisticas() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== CACHÉ EN MEMORIA COMPARTIDA (MappedByteBuffer / mmap) ===\n");
        sb.append("Capacidad: ").append(MAX_SLOTS).append(" slots x ").append(TAMANO_SLOT_BYTES / 1024).append(" KB\n");
        sb.append("Cache HITS (lecturas desde RAM compartida): ").append(cacheHits.get()).append("\n");
        sb.append("Cache MISSES (lecturas desde disco): ").append(cacheMisses.get()).append("\n");
        sb.append("Archivos actualmente en caché (").append(indiceSlots.size()).append("):\n");
        for (Map.Entry<String, SlotInfo> e : indiceSlots.entrySet()) {
            sb.append(String.format(" - %-24s | Slot #%d | %d bytes | %d accesos%n",
                    e.getKey(), e.getValue().indiceSlot, e.getValue().longitudBytes, e.getValue().accesos));
        }
        return sb.toString();
    }
}
