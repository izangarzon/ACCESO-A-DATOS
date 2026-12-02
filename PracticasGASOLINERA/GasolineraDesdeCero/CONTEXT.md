# CONTEXT.md — GasolineraDesdeCero

Contexto **específico de esta práctica**. Explica cómo hemos trabajado y qué fases
llevamos hechas para poder continuar en otro dispositivo sin repetir decisiones.

- Instrucciones generales y demostraciones: `README.md`.
- Índice y estado de la entrega: `docs/00_entrega.md`.
- Contexto general del repositorio: `CONTEXT.md` en la raíz.

**Actualizado:** 2026-12-01  
**Carpeta:** `PracticasGASOLINERA/GasolineraDesdeCero/`  
**Fase actual:** fase 1 terminada (diseño relacional, dominio y documentación de la entrega). Fase 2 iniciada: solo conexiones JDBC, todavía sin DAO ni consultas de datos.  
**Último commit de esta carpeta:** `04247ed` (2026-11-30). El commit `55a90c1` actualizó el `CONTEXT.md` general de la raíz.

## 1. Cómo hemos trabajado

1. **Leer un apartado cada vez** de `EnunciadoPractica.md` y razonar en voz alta las decisiones antes de escribir código.
2. **Presentar las decisiones como preguntas con opciones.** El usuario elige la opción recomendada o la que prefiera. No se ejecuta nada hasta que confirma. Las tres rondas grandes (ventas, devoluciones e incidencias) se preguntaron juntas para avanzar más rápido, manteniendo el mismo flujo.
3. **Explicar los cambios de forma sencilla y paso a paso**: qué clases y métodos se han tocado, para qué sirve cada parte y ejemplos numéricos. Si se crea una clase nueva, mostrar su código completo en la respuesta.
4. **Mantener el estilo del proyecto**: Java 21, programación orientada a objetos sencilla, atributos `private`, getters y setters, nombres descriptivos, `BigDecimal` para importes y redondeo `HALF_UP`. Sin patrones de diseño ni librerías nuevas sin necesidad.
5. **No tocar lo que ya funciona**: la aplicación CSV/JSON original y las interfaces `I_AlmacenamientoCliente` e `I_AlmacenamientoPago` siguen intactas. `Pago` sigue siendo de combustible.
6. **Trabajar solo en esta carpeta**, salvo que el usuario pida expresamente mirar otra. En la fase 2 se miró `Practica2GasolineraBaseDeDatos` porque él pidió sacar de ahí los nombres de las variables y las versiones de los drivers.
7. **Probar cada apartado** con una clase `Demostracion...` del dominio. Al terminar, compilar todo y ejecutar las diez demostraciones (las nueve de dominio y la nueva de conexiones).
8. **Documentar en `README.md`** las decisiones, los diccionarios de tablas y los comandos. Las reglas que MySQL no garantiza están como notas numeradas al final de `sql/01_esquema.sql` y en `docs/07_reglas_de_negocio.md`. No se ha hecho diagrama entidad-relación.
9. **Git solo con permiso explícito.** Cuando el usuario lo pide, se añaden únicamente los archivos de esta carpeta; `.idea/`, `*.iml` y `out/` quedan fuera. Los commits se han hecho por fases, uno por tanda de trabajo.
10. **Comentarios para aprender**: antes de ejecutar se indica qué hay que configurar y, si hay un error, se explican motivo, lugar y forma de corregirlo. Esa norma se añadió a `AGENTS.md` en esta fase.
11. **Fase 2 sin consultas**: hay `pom.xml`, drivers, `ConexionMySQL` y `ConexionSQLite`, pero solo abren/cierran conexiones. No hay DAO, `PreparedStatement`, transacciones ni consultas de datos.

## 2. Fases realizadas

| Fase | Apartado | Commit | Qué se añadió |
| --- | --- | --- | --- |
| 1 | Proyecto base y «El encargo» | `5936e19` (2026-11-27) | Se copia la app CSV/JSON (`Main`, `Gasolinera`, `Cliente`, `Pago`, interfaces y almacenamientos), `EnunciadoPractica.md`, `README.md`, `sql/01_esquema.sql` y `Validaciones`. |
| 2 | Estaciones y personal | `5936e19` (2026-11-27) | `Estacion`, `ConfiguracionFacturacion`, `Surtidor`, `TipoCombustible`, `EstadoServicio`, la jerarquía `Funcion` y `CondicionFuncion`, `Empleado` y las demostraciones de estaciones y personal. |
| 3 | Clientes y tarjetas | `21f8fab` (2026-11-30) | `gasolinera.dominio.Cliente`, `TarjetaFidelizacion` y `DemostracionClientes`. El `Cliente` original del paquete por defecto no se toca. |
| 4 | Tienda, proveedores y campañas | `f597d90` (2026-11-30) | `Producto`/`ProductoEnvasado`/`ProductoGranel`, `LineaTicket`, `Proveedor`, `AcuerdoSuministro`, `Campania`, `InscripcionCampania` y tres demostraciones. |
| 5 | Ventas, devoluciones e incidencias | `164c55b` (2026-11-30) | `Venta`, `LineaVenta`, `Cobro`, `EstadoVenta`, `MedioPago`, `Devolucion`, `Incidencia`, `EstadoIncidencia` y tres demostraciones. `Producto.validarCantidad(...)` pasó a ser pública. |
| 6 | Cierre de la entrega | `04247ed` (2026-11-30) | Subido desde otro dispositivo: `docs/00_entrega.md`, `02`, `06`, `07`, `08`, `09`, `sql/02_triggers.sql`, `03_datos.sql`, `04_comprobaciones.sql`, `CambioPrecio.java` y `AUDITORIA_IA.odt`. |
| 7 | Contexto general del repositorio | `55a90c1` (2026-12-01) | Se completa el `CONTEXT.md` de la raíz con la estructura y el estado reales. |
| 8 | Inicio de la fase 2 (sin commitear) | — | `pom.xml` con los dos drivers, `ConexionMySQL`, `ConexionSQLite`, `DemostracionConexiones`, norma nueva en `AGENTS.md` y cambios en `README.md`, este `CONTEXT.md` y `.gitignore`. |

Antes de la fase 1 existía el commit `29870ba` (*Inicio Copilot*), que no es parte de esta práctica.

## 3. Decisiones ya tomadas (no volver a preguntar)

- **El encargo:** conservar CSV y JSON; las interfaces no se modifican; MySQL será otra implementación detrás de esas interfaces; CSV y JSON no se sincronizan.
- **Estaciones:** enums en Java y `VARCHAR` + `CHECK` en SQL. El alta conjunta con la ficha de facturación y la prohibición de quitar el último surtidor se validan en Java y se repetirán en JDBC.
- **Personal:** jerarquía de funciones y de condiciones; una tabla de condiciones por tipo; el supervisor es un campo aparte de las funciones; al menos teléfono o email.
- **Clientes y tarjetas:** al menos teléfono o email; matrícula opcional; referencia cruzada `Cliente.tarjeta` / `TarjetaFidelizacion.titular`; tarjetas sin titular que se pueden liberar y reasignar.
- **Productos:** jerarquía abstracta, una sola tabla con `CHECK`, precisión de pesada como número de decimales, redondeo común en `Validaciones.redondearImporte(...)`.
- **Proveedores:** un acuerdo vigente por pareja proveedor-producto, sin fechas ni historial; al menos un acuerdo para considerar completo a cada lado; al menos teléfono o email.
- **Campañas:** nombres sin ñ (`campania`, `Campania`); la fecha de inscripción debe estar entre inicio y fin; cliente registrado sin exigir tarjeta; solo alta.
- **Ventas:** `Cobro` nuevo y `Pago` intacto; estados `BORRADOR → PENDIENTE_PAGO → PAGADA`; `importe_total` copiado en la venta; `LineaVenta` con precio cobrado, sin reutilizar `LineaTicket`; medios `EFECTIVO`, `TARJETA`, `TRANSFERENCIA`.
- **Devoluciones:** acumulado en `LineaVenta`; reintegro proporcional con `HALF_UP` y tope al importe pendiente; `Producto.validarCantidad(...)` pública; una devolución por línea, sin documento agrupador.
- **Incidencias:** estados `ABIERTA → EN_CURSO → RESUELTA`; el responsable debe trabajar en la misma estación; al resolver se conserva quién la atendió.
- **Historial de precios:** trigger `trg_producto_precio_historial`, `AFTER UPDATE`, solo con cambios reales de precio, dentro de la misma transacción. `CambioPrecio` es de solo lectura.
- **Credenciales:** `ConexionMySQL` ya usa `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD` con `System.getenv(...)`, con valores de ejemplo del aula (URL de `gasolinera_mysql`, usuario `gasolinera`, clave `1234`). No hay credenciales reales en el código y la contraseña nunca se imprime. El usuario decide los valores en cada dispositivo; las clases no hay que editarlas.
- **Conexiones (fase 2):** `try-with-resources`, `DriverManager`, `PRAGMA foreign_keys = ON` en cada conexión SQLite y fichero `gasolinera.sqlite` en la raíz de la práctica, ignorado por Git junto con `target/`. Si MySQL falla, la demo avisa con motivo/SQLState/lugar/solución y sigue con SQLite.

## 4. Estado actual y comprobación

- **Clases Java:** 63 ficheros `.java` (60 de la fase 1 + `ConexionMySQL`, `ConexionSQLite` y `DemostracionConexiones`). Compilan con Java 21.
- **Demostraciones:** diez, una por bloque (`DemostracionEstaciones`, `...Personal`, `...Clientes`, `...Productos`, `...Proveedores`, `...Campanias`, `...Ventas`, `...Devoluciones`, `...Incidencias` y `...Conexiones`). Las diez terminan con código de salida 0.
- **SQL:** 23 tablas en `01_esquema.sql`; trigger en `02_triggers.sql`; datos de ejemplo en `03_datos.sql`; pruebas y errores deliberados en `04_comprobaciones.sql`. Requiere MySQL 8.0.16+ y un cliente que entienda `DELIMITER`.
- **Sin ejecutar en MySQL real:** los scripts están revisados de forma estática. Esa es la última comprobación pendiente (`docs/00_entrega.md`, apartado 5).
- **Documentos de entrega:** `docs/00_entrega.md` es el índice; `docs/02...` el modelo y diccionario; `docs/06...` la justificación Java/MySQL; `docs/07...` reglas garantizadas y pendientes; `docs/08...` las tres operaciones JDBC futuras; `docs/09...` el texto de la auditoría.
- **Verificación de la fase 2 (2026-12-01):** en este equipo no está instalado Maven. Se compilaron los 63 `.java` con `javac` y los JAR `mysql-connector-j-9.2.0.jar` y `sqlite-jdbc-3.49.1.0.jar` descargados en una carpeta temporal. La demo mostró MySQL no disponible (SQLState `08S01`, lugar `ConexionMySQL.getConnection(ConexionMySQL.java:48)`) y SQLite correcta (versión 3.49.1, ruta absoluta y `PRAGMA = 1`). El `pom.xml` está preparado para ejecutar con Maven en otro dispositivo.

Desde esta carpeta (sustituye `<JAR>` por la ruta a los dos drivers):

```text
javac -encoding UTF-8 -cp "<JAR>\mysql-connector-j-9.2.0.jar;<JAR>\sqlite-jdbc-3.49.1.0.jar" -d out src/*.java src/gasolinera/dominio/*.java src/gasolinera/persistencia/*.java
java -cp out gasolinera.dominio.DemostracionEstaciones
java -cp out gasolinera.dominio.DemostracionPersonal
java -cp out gasolinera.dominio.DemostracionClientes
java -cp out gasolinera.dominio.DemostracionProductos
java -cp out gasolinera.dominio.DemostracionProveedores
java -cp out gasolinera.dominio.DemostracionCampanias
java -cp out gasolinera.dominio.DemostracionVentas
java -cp out gasolinera.dominio.DemostracionDevoluciones
java -cp out gasolinera.dominio.DemostracionIncidencias
java -cp "out;<JAR>\mysql-connector-j-9.2.0.jar;<JAR>\sqlite-jdbc-3.49.1.0.jar" gasolinera.dominio.DemostracionConexiones
```

Con Maven, en vez de lo anterior: `mvn clean compile` y `mvn -q exec:java -Dexec.mainClass=gasolinera.dominio.DemostracionConexiones`. Antes de ejecutar hay que definir las tres variables de entorno de MySQL en el dispositivo (comandos PowerShell en el `README.md`).

Orden de los scripts: `sql/01_esquema.sql` → `02_triggers.sql` → `03_datos.sql` → `04_comprobaciones.sql`. `03_datos.sql` solo sobre tablas vacías; `04_comprobaciones.sql` se ejecuta entero en una sola sesión.

## 5. Pendiente

1. Ejecutar los cuatro scripts en un MySQL real y leer los resultados de `04_comprobaciones.sql`.
2. Crear los DAO dentro del ya existente `gasolinera.persistencia`, siguiendo las tres operaciones descritas en `docs/08_operaciones_jdbc_futuras.md`, y conectarlos a `Main`.
3. Repetir dentro de la transacción JDBC las reglas pendientes P1-P16 de `docs/07_reglas_de_negocio.md`.
4. Migrar CSV/JSON a MySQL conservando los ficheros originales.
5. Aclarar la reorganización local de proyectos que queda reflejada en el `CONTEXT.md` de la raíz: hay 134 ficheros borrados y cuatro carpetas nuevas sin seguimiento que **no** se han subido.

## 6. Cómo continuar desde otro dispositivo

1. `git pull origin main`.
2. Leer este archivo, `README.md` y `docs/00_entrega.md`. No hace falta releer todo el enunciado para saber dónde estamos.
3. Compilar y ejecutar las diez demostraciones para confirmar que el punto de partida es el mismo. Para la de conexiones hay que tener los drivers (Maven los descarga) y definir las variables de entorno de MySQL; si MySQL no está disponible, debe avisar y seguir con SQLite.
4. Seguir con el siguiente apartado que indique el usuario: aplicar el mismo flujo de **leer → decidir → preguntar → ejecutar tras confirmación → explicar y probar**.
5. No hacer commit ni push salvo petición explícita. Si la pide, añadir solo los archivos de esta carpeta.
