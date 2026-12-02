# Entrega de la práctica

Este documento sirve de índice de la entrega. El `README.md` sigue siendo el
documento de trabajo con las instrucciones generales del proyecto; aquí se
recoge el estado final y se enlazan los documentos que completan los apartados
de la entrega.

## 1. Contenido de la entrega

| Apartado del enunciado | Archivo o carpeta | Estado |
| --- | --- | --- |
| 1. Proyecto Java actualizado y compilable, con CSV y JSON | `src/`, `clientes.csv`, `pagos.csv`, `clientes.json`, `pagos.json` | Completo. Compila con Java 21. |
| 2. Modelo relacional y diccionario de datos, sin diagrama E-R | `docs/02_modelo_relacional_y_diccionario.md` | Completo. |
| 3. Scripts SQL en una carpeta ordenada | `sql/01_esquema.sql`, `sql/02_triggers.sql`, `sql/03_datos.sql`, `sql/04_comprobaciones.sql` | Completo. Pendiente de ejecución en el MySQL de clase. |
| 4. `README.md` con requisitos, conexión sin credenciales, orden y demostración | `README.md` | Existente. Actualizado después con la fase 2 (drivers y variables de entorno). |
| 5. `AGENTS.md` con información para agentes | `AGENTS.md` (raíz del repositorio) | Existente. Actualizado con la norma de comentarios explicativos. |
| 6. Justificación del modelo Java y su correspondencia con MySQL | `docs/06_justificacion_modelo_java_mysql.md` | Completo. |
| 7. Reglas garantizadas y pendientes, tratamiento y evidencias | `docs/07_reglas_de_negocio.md` | Completo. |
| 8. Tres operaciones futuras mediante JDBC | `docs/08_operaciones_jdbc_futuras.md` | Completo. |
| 9. `AUDITORIA_IA.odt` con casos concretos | `AUDITORIA_IA.odt` | Completo. El texto fuente está en `docs/09_auditoria_ia.md`. |

## 2. Orden de ejecución de los scripts

Los tres primeros scripts se ejecutan **en este orden** sobre un entorno vacío.
El cuarto solo comprueba y puede ejecutarse tantas veces como se quiera.

1. `sql/01_esquema.sql`: crea la base `gasolinera_mysql` y las 23 tablas.
2. `sql/02_triggers.sql`: crea el trigger `trg_producto_precio_historial`.
3. `sql/03_datos.sql`: carga los datos de ejemplo. Incluye un cambio real de
   precio que genera la primera entrada del historial.
4. `sql/04_comprobaciones.sql`: consultas de diseño, pruebas del trigger,
   errores deliberados y comprobación de las reglas pendientes.

### Desde la terminal de MySQL

```text
mysql -u root -p < sql/01_esquema.sql
mysql -u root -p < sql/02_triggers.sql
mysql -u root -p < sql/03_datos.sql
mysql -u root -p < sql/04_comprobaciones.sql
```

### Desde MySQL Workbench

Abrir cada archivo y ejecutarlo entero con el botón del rayo. El archivo
`04_comprobaciones.sql` debe ejecutarse **de una sola vez y en la misma
sesión**, porque usa variables de sesión (`@historial_antes`, etc.) y
procedimientos temporales.

### Requisitos del cliente

- MySQL 8.0.16 o posterior, para que se apliquen los `CHECK`.
- Un cliente que entienda `DELIMITER`, porque `02_triggers.sql` y
  `04_comprobaciones.sql` lo usan.
- No hace falta desactivar claves foráneas en ningún momento.

## 3. Resultado esperado de la carga

Al terminar `03_datos.sql`, la base debe contener:

| Tabla | Filas esperadas |
| --- | ---: |
| `estacion` | 5 |
| `configuracion_facturacion` | 5 |
| `surtidor` | 8 |
| `empleado` | 6 |
| `funcion` | 4 |
| `asignacion_funcion` | 8 |
| `condicion_cajero` | 2 |
| `condicion_expendedor` | 2 |
| `condicion_responsable_tienda` | 2 |
| `condicion_jefe_estacion` | 2 |
| `cliente` | 6 |
| `tarjeta_fidelizacion` | 5 |
| `producto` | 6 |
| `historial_precio` | 1 |
| `proveedor` | 5 |
| `acuerdo_suministro` | 13 |
| `campania` | 5 |
| `inscripcion_campania` | 7 |
| `venta` | 5 |
| `linea_venta` | 10 |
| `cobro` | 6 |
| `devolucion` | 5 |
| `incidencia` | 5 |

El script termina con el mensaje `Datos de ejemplo cargados correctamente.`

## 4. Comprobación de Java

Desde la carpeta `PracticasGASOLINERA/GasolineraDesdeCero`:

```text
javac -encoding UTF-8 -d out src/*.java src/gasolinera/dominio/*.java
```

Compilan 60 clases de la fase 1. Con las clases de conexión de la fase 2 son 63 y
hay que añadir los JAR de los drivers al classpath (ver `README.md`). Las nueve
demostraciones del dominio se ejecutan con:

```text
java -cp out gasolinera.dominio.DemostracionEstaciones
java -cp out gasolinera.dominio.DemostracionPersonal
java -cp out gasolinera.dominio.DemostracionClientes
java -cp out gasolinera.dominio.DemostracionProductos
java -cp out gasolinera.dominio.DemostracionProveedores
java -cp out gasolinera.dominio.DemostracionCampanias
java -cp out gasolinera.dominio.DemostracionVentas
java -cp out gasolinera.dominio.DemostracionDevoluciones
java -cp out gasolinera.dominio.DemostracionIncidencias
```

## 5. Fase 2 iniciada (después de esta entrega)

Una vez cerrada la entrega de la fase 1 se añadió `pom.xml` con los drivers
MySQL y SQLite, y las clases `gasolinera.persistencia.ConexionMySQL`,
`gasolinera.persistencia.ConexionSQLite` y
`gasolinera.dominio.DemostracionConexiones`. Solo abren y cierran conexiones:
no hay DAO, `PreparedStatement` ni consultas de datos. La configuración de MySQL
se lee de `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y
`GASOLINERA_MYSQL_PASSWORD`. Los detalles están en `README.md` y en el
`CONTEXT.md` específico de la práctica.

## 6. Limitación conocida

En el equipo donde se preparó esta fase no había servidor ni cliente MySQL
instalado. Por ese motivo los scripts están revisados de forma estática
(columnas, claves, número de filas y equilibrio de `BEGIN/END`) pero todavía no
se han ejecutado contra un servidor real. La ejecución en el MySQL de clase es
la última comprobación pendiente, junto con la lectura de los resultados que
`04_comprobaciones.sql` deja comentados.
