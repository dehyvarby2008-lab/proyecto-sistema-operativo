# Documento Técnico — SuperForo Concurrente

**Proyecto:** Servidor de Archivos Concurrente y Seguro — SuperForo Uniamazonia  
**Área:** Sistemas Operativos  
**Tecnologías:** Java (JDK 26 según `pom.xml`), Apache Maven, Sockets TCP, Swing, NIO (`MappedByteBuffer`)  

---

## 1. Resumen Ejecutivo

**SuperForo Concurrente** implementa una arquitectura cliente-servidor en Java orientada a demostrar conceptos fundamentales de Sistemas Operativos aplicados a un sistema de foro académico universitario:

1. **Concurrencia multi-hilo:** atención simultánea de múltiples clientes mediante hilos independientes (`Thread` por cada conexión TCP en `ServidorArchivosConcurrente`).
2. **Sincronización Lectores-Escritores:** control de acceso concurrente por archivo mediante `ReentrantReadWriteLock` en modo justo (`fair = true`) en `GestorBloqueos`.
3. **Prevención de interbloqueos (*deadlocks*) e inanición (*starvation*):** adquisición temporal con `tryLock` (timeout de 5 segundos), ordenamiento lexicográfico de recursos y liberación automática de bloqueos ante desconexiones abruptas.
4. **Caché en memoria compartida (`mmap`):** región mapeada en memoria mediante `MappedByteBuffer` (`CacheMemoriaCompartida`) con política de reemplazo **LFU** (*Least Frequently Used*).
5. **Control de acceso (ACL):** matriz de permisos por rol y por usuario (`MatrizAcceso` + `Permiso`) y sanitización contra *Path Traversal*.

---

## 2. Arquitectura General

```mermaid
flowchart LR
    C1["Cliente 1 (VentanaLogin / GUI)"] -->|TCP :5050| S["ServidorArchivosConcurrente"]
    C2["Cliente N (ClienteServidorArchivos)"] -->|TCP :5050| S
    S --> H["ManejadorCliente (1 Thread por conexión)"]
    H --> ACL["MatrizAcceso (ACL)"]
    H --> GB["GestorBloqueos (ReadWriteLock)"]
    H --> SHM["CacheMemoriaCompartida (MappedByteBuffer)"]
    H --> FS[("Disco: servidor_data/*.txt")]
    SHM -.->|mmap| SHMF[(".shm_cache.bin (1 MB)")]
```

### Flujo de una operación `READ`

```mermaid
sequenceDiagram
    participant C as ClienteServidorArchivos
    participant H as ManejadorCliente
    participant ACL as MatrizAcceso
    participant GB as GestorBloqueos
    participant SHM as CacheMemoriaCompartida
    participant D as Disco (.txt)

    C->>H: READ|comunidad_COM-01.txt
    H->>ACL: puedeLeer(correo, rol, archivo)
    alt Sin permiso
        ACL-->>H: false
        H-->>C: ERROR_ACCESO_DENEGADO
    else Permitido
        H->>GB: adquirirLectura(archivo) [timeout 5s]
        GB-->>H: true
        H->>SHM: obtener(archivo)
        alt CACHE_HIT
            SHM-->>H: contenido
            H-->>C: OK|base64|CACHE_HIT
        else CACHE_MISS
            H->>D: leerArchivoDisco(archivo)
            D-->>H: contenido
            H->>SHM: guardar(archivo, contenido)
            H-->>C: OK|base64|CACHE_MISS
        end
        H->>GB: liberarLectura(archivo)
    end
```

---

## 3. Estructura de Paquetes y Clases

Ubicación base: `SuperForoProject/src/main/java/co/edu/uniamazonia/superforo/`

| Paquete | Clases principales | Responsabilidad |
| :--- | :--- | :--- |
| `servidor` | `ServidorArchivosConcurrente`, `GestorBloqueos`, `CacheMemoriaCompartida`, `MatrizAcceso`, `Permiso` | Servidor TCP multi-hilo, sincronización, caché `mmap` y control de acceso ACL. |
| `cliente` | `ClienteServidorArchivos` | Cliente TCP síncrono (`synchronized enviarComando`), codificación Base64 y sincronización del modelo en memoria. |
| `interfaz` | `VentanaLogin`, `VentanaPrincipalSuperForo`, `InterfazSuperForo` | Interfaz gráfica Swing conectada al servidor y versión consola. |
| `mundo` | `SuperForo`, `Usuario`, `Estudiante`, `Docente`, `Administrativo`, `Comunidad`, `Publicacion`, `Pregunta`, `AvisoOficial`, `Comentario`, `Moderacion` | Modelo de dominio orientado a objetos del foro académico. |
| `test` | `TestSuperForo` | Matriz de pruebas funcionales y casos límite en consola. |

---

## 4. Concurrencia y Sincronización (`GestorBloqueos`)

### 4.1 Modelo Multi-Hilo
- `ServidorArchivosConcurrente` escucha en el puerto TCP `5050` (`PUERTO_POR_DEFECTO`) mediante `ServerSocket`.
- Por cada cliente aceptado, incrementa un contador atómico (`AtomicInteger clientesActivos`) y lanza un hilo independiente ejecutando `ManejadorCliente`.

### 4.2 Lectores y Escritores
- Se mantiene un mapa concurrente `ConcurrentHashMap<String, ReentrantReadWriteLock>` con un lock independiente por cada nombre de archivo.
- Cada lock se instancia con **`fair = true`** (`new ReentrantReadWriteLock(true)`), garantizando orden FIFO aproximado entre hilos en espera y evitando inanición de escritores o lectores.
- **Lectura (`adquirirLectura`):** múltiples hilos pueden leer simultáneamente mientras no haya un escritor activo.
- **Escritura (`adquirirEscritura`):** acceso exclusivo; bloquea tanto a otros escritores como a lectores sobre ese archivo específico.

### 4.3 Prevención de Deadlocks y Recuperación ante Fallos
1. **Espera acotada (`tryLock`):** tanto lectura como escritura usan `tryLock(5L, TimeUnit.SECONDS)` (`TIMEOUT_SEGUNDOS = 5L`). Si expira el tiempo, retorna `false` y el servidor responde `ERROR_TIMEOUT|...` en lugar de quedar bloqueado indefinidamente.
2. **Ordenamiento de recursos:** `ordenarRecursosSinDeadlock(List<String>)` ordena alfabéticamente los nombres de archivos para romper la condición de espera circular (Coffman) cuando se requieran múltiples recursos.
3. **Limpieza garantizada por hilo:** `locksPorHilo` (`ConcurrentHashMap<Long, List<LockActivo>>`) registra los bloqueos activos de cada `Thread`. En el bloque `finally` de `ManejadorCliente.run()`, se invoca `gestorBloqueos.liberarTodosLosLocksDelHiloActual()` para evitar locks huérfanos si un cliente se desconecta bruscamente.

---

## 5. Caché en Memoria Compartida (`CacheMemoriaCompartida`)

- **Mecanismo del SO:** utiliza `FileChannel.map(FileChannel.MapMode.READ_WRITE, 0, TAMANO_TOTAL_SHM)` sobre el archivo `.shm_cache.bin` dentro del directorio de datos (`servidor_data/`), exponiendo una región `MappedByteBuffer` (`mmap`).
- **Capacidad:**
  - `MAX_SLOTS = 8`
  - `TAMANO_SLOT_BYTES = 128 * 1024` (128 KB por archivo)
  - `TAMANO_TOTAL_SHM = 1024 KB` (1 MB)
- **Reglas de almacenamiento y reemplazo:**
  - Si un archivo supera `128 KB`, no se almacena en caché y se elimina su entrada de `indiceSlots`.
  - Si los 8 slots están ocupados, `expulsarMenosUsado()` aplica política **LFU** (*Least Frequently Used*), desalojando el archivo con menor contador `accesos`.
  - Al ejecutar `WRITE` o `APPEND_LINE`, el servidor escribe en disco y actualiza inmediatamente la caché con `cacheShm.guardar(...)` (estrategia *write-through*). En registro de usuarios, se invalida `usuarios.txt` con `cacheShm.invalidar("usuarios.txt")`.
- **Métricas:** registra `cacheHits` y `cacheMisses` mediante `AtomicInteger`, consultables con el comando `CACHE_STATS`.

---

## 6. Seguridad y Matriz de Control de Acceso (`MatrizAcceso`)

### 6.1 Niveles de Permiso (`Permiso`)
- `DENEGADO`
- `LECTURA`
- `ESCRITURA`
- `LECTURA_ESCRITURA`

### 6.2 Matriz de Permisos por Rol (Valores por defecto)

| Archivo | `Estudiante` | `Docente` | `Administrativo` |
| :--- | :--- | :--- | :--- |
| `comunidad_COM-01.txt` | `LECTURA_ESCRITURA` | `LECTURA_ESCRITURA` | `LECTURA_ESCRITURA` |
| `comunidad_COM-02.txt` | `LECTURA_ESCRITURA` | `LECTURA_ESCRITURA` | `LECTURA_ESCRITURA` |
| `comunidad_COM-03.txt` | `LECTURA_ESCRITURA` | `LECTURA_ESCRITURA` | `LECTURA_ESCRITURA` |
| `avisos_oficiales.txt` | `LECTURA` | `LECTURA` | `LECTURA_ESCRITURA` |
| `reporte_superforo.txt` | `LECTURA` | `LECTURA_ESCRITURA` | `LECTURA_ESCRITURA` |
| `usuarios.txt` | `DENEGADO` | `DENEGADO` | `LECTURA_ESCRITURA` |

> **Nota:** `MatrizAcceso.asignarPermisoUsuario(correo, archivo, permiso)` permite sobrescribir permisos para un usuario específico por encima de su rol. Además, `sanitizarNombreArchivo()` elimina rutas relativas (`../` o `\`) para prevenir ataques de *Path Traversal*.

---

## 7. Protocolo de Comunicación TCP

Comunicación orientada a líneas de texto UTF-8 sobre socket TCP (`|` como separador de campos y Base64 para contenidos multilínea o con caracteres especiales).

| Comando | Parámetros | Autenticación | Descripción |
| :--- | :--- | :---: | :--- |
| `AUTH` | `correo\|clave` | No | Valida credenciales contra `usuarios.txt` y fija sesión en el hilo. |
| `REGISTER_ESTUDIANTE` | `id\|nombre\|correo\|clave\|programa\|semestre` | No | Registra un nuevo estudiante verificando unicidad de ID y correo. |
| `REGISTER_USUARIO` | `rol\|id\|nombre\|correo\|clave\|extra1\|extra2` | Sí + ACL | Registra usuarios internos (requiere escritura en `usuarios.txt`). |
| `GET_USERS` | — | Sí | Retorna metadatos de usuarios con contraseña enmascarada (`****`) en Base64. |
| `LIST_FILES` | — | Sí | Lista los archivos `.txt` disponibles en `directorioDatos`. |
| `READ` | `archivo.txt` | Sí + ACL | Lee el archivo desde caché o disco; responde `OK\|base64\|CACHE_HIT` o `CACHE_MISS`. |
| `WRITE` | `archivo.txt\|base64` | Sí + ACL | Sobrescribe el archivo en disco y actualiza la caché compartida. |
| `APPEND_LINE` | `archivo.txt\|base64_linea` | Sí + ACL | Agrega una línea al final del archivo y actualiza la caché. |
| `CACHE_STATS` | — | Sí | Retorna estadísticas de hits/misses y slots ocupados (Base64). |
| `ACL_INFO` | — | Sí | Retorna el resumen de permisos del usuario autenticado (Base64). |
| `QUIT` | — | No | Cierra ordenadamente la sesión del cliente. |

### Códigos de Respuesta
- `OK|...`: operación exitosa.
- `ERROR|...`: error de sintaxis, negocio o estado.
- `ERROR_AUTH|...`: credenciales inválidas.
- `ERROR_ACCESO_DENEGADO|...`: denegado por `MatrizAcceso`.
- `ERROR_TIMEOUT|...`: timeout o interrupción al adquirir bloqueo en `GestorBloqueos`.

---

## 8. Persistencia en Disco (`servidor_data/`)

Al iniciar, `ServidorArchivosConcurrente` crea la carpeta `servidor_data/` (si no existe) e inicializa los siguientes archivos si están ausentes:
- `usuarios.txt`: registros separados por `;` (`Rol;ID;Nombre;Correo;Clave;Extra1;Extra2`).
- `comunidad_COM-01.txt`, `comunidad_COM-02.txt`, `comunidad_COM-03.txt`: publicaciones (`PREGUNTA` / `COMENTARIO`) con títulos y contenidos codificados en Base64.
- `avisos_oficiales.txt`: avisos institucionales (`AVISO`).
- `reporte_superforo.txt`: archivo de reporte general.
- `.shm_cache.bin`: archivo binario de 1 MB respaldando la región `MappedByteBuffer`.

---

## 9. Compilación y Ejecución

Desde `SuperForoProject/`:

```bash
# Compilar proyecto
mvn compile

# 1. Iniciar servidor concurrente (puerto 5050)
mvn exec:java -Dexec.mainClass="co.edu.uniamazonia.superforo.servidor.ServidorArchivosConcurrente"

# 2. Iniciar cliente gráfico (VentanaLogin)
mvn exec:java

# 3. Ejecutar pruebas funcionales
mvn test-compile exec:java -Dexec.mainClass="co.edu.uniamazonia.superforo.test.TestSuperForo" -Dexec.classpathScope="test"
```
