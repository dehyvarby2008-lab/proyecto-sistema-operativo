# SuperForo Concurrente — Proyecto de Sistemas Operativos

Implementación de un **Servidor de Archivos Concurrente y Seguro** integrado con la aplicación **SuperForo Uniamazonia** (Java + Maven + Swing).

## Características principales (Sistemas Operativos)

- **Concurrencia multi-cliente (`ServidorArchivosConcurrente`):** servidor TCP (puerto `5050` por defecto) que atiende múltiples clientes simultáneamente asignando un hilo por conexión.
- **Control de Lectores y Escritores (`GestorBloqueos`):** sincronización por archivo mediante `ReentrantReadWriteLock(fair = true)` para evitar inanición (*starvation*) y prevención de interbloqueos (*deadlocks*) con `tryLock` con timeout (5 s), ordenamiento lexicográfico y seguimiento de locks por hilo.
- **Caché en Memoria Compartida (`CacheMemoriaCompartida`):** mapeo directo a memoria compartida del sistema operativo mediante `MappedByteBuffer` (`mmap`, 8 slots de 128 KB) para acelerar lecturas frecuentes.
- **Matriz de Control de Acceso / ACL (`MatrizAcceso`, `Permiso`):** validación de permisos (`LECTURA`, `ESCRITURA`, `LECTURA_ESCRITURA`, `DENEGADO`) por rol (`Estudiante`, `Docente`, `Administrativo`) y excepciones por usuario.

## Estructura del proyecto

```text
proyecto-sistema-operativo/
├── .gitignore
├── README.md
└── SuperForoProject/
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── data/
        │   │   └── reporte_superforo.txt
        │   └── java/co/edu/uniamazonia/superforo/
        │       ├── cliente/      # ClienteServidorArchivos
        │       ├── interfaz/     # VentanaLogin, VentanaPrincipalSuperForo, InterfazSuperForo
        │       ├── mundo/        # Dominio (SuperForo, Usuario, Comunidad, Publicacion, etc.)
        │       └── servidor/     # ServidorArchivosConcurrente, GestorBloqueos, CacheMemoriaCompartida, MatrizAcceso
        └── test/
            └── java/co/edu/uniamazonia/superforo/test/
                └── TestSuperForo.java
```

## Requisitos

- **Java JDK** (configurado en `pom.xml` con `maven.compiler.release` `26`)
- **Apache Maven 3.x**

## Compilación y ejecución

Desde la carpeta `SuperForoProject`:

```bash
cd SuperForoProject
mvn compile
```

1. **Iniciar el servidor concurrente** (`ServidorArchivosConcurrente`, puerto `5050`):
   ```bash
   mvn exec:java -Dexec.mainClass="co.edu.uniamazonia.superforo.servidor.ServidorArchivosConcurrente"
   ```
2. **Iniciar el cliente con interfaz gráfica** (`VentanaLogin`):
   ```bash
   mvn exec:java
   ```
3. **Ejecutar las pruebas funcionales** (`TestSuperForo`):
   ```bash
   mvn test-compile exec:java -Dexec.mainClass="co.edu.uniamazonia.superforo.test.TestSuperForo" -Dexec.classpathScope="test"
   ```

## Usuarios de prueba iniciales

El servidor inicializa automáticamente los archivos de datos si no existen, incluyendo estas cuentas de prueba:

| Rol | Correo | Contraseña |
| :--- | :--- | :--- |
| Estudiante | `dehy.valderrama@udla.edu.co` | `1234` |
| Docente | `yu.castro@udla.edu.co` | `admin123` |
| Administrativo | `laura.gomez@udla.edu.co` | `chaira123` |
