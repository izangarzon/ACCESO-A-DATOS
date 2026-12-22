# Gasolinera desde cero

Práctica de 2.º DAM de Acceso a Datos. Parte de la aplicación de clientes y pagos (CSV y JSON) y amplía el modelo para gestionar la tienda y la actividad diaria de las estaciones.

La **fase 1** (diseño relacional, clases del dominio y trigger de cambios de precio) está terminada. Se ha iniciado la **fase 2**: infraestructura de conexión JDBC a MySQL y SQLite. Todavía no hay consultas de datos ni DAO.

## Requisitos

- Java 21.
- MySQL 8.0.16 o posterior, porque el esquema usa restricciones `CHECK`.
- Un cliente MySQL que admita `DELIMITER` para ejecutar los scripts.
- Maven (recomendado): hay un `pom.xml` con los drivers `com.mysql:mysql-connector-j:9.2.0` y `org.xerial:sqlite-jdbc:3.49.1.0`. Si no tienes Maven instalado, puedes compilar con `javac` y los dos JAR en el classpath.
- MySQL debe estar iniciado para la conexión MySQL. Si no lo está, la demostración avisa del error y sigue con SQLite.

## Organización del proyecto

- `src/`: aplicación original en el paquete por defecto (`Main`, `Gasolinera`, `Cliente`, `Pago`, interfaces y almacenamientos CSV/JSON).
- `src/gasolinera/dominio/`: modelo nuevo de la ampliación. Estaciones (`Estacion`, `ConfiguracionFacturacion`, `Surtidor`, `TipoCombustible`, `EstadoServicio`, `DemostracionEstaciones`); personal (`Empleado`, `Funcion`, `Cajero`, `Expendedor`, `ResponsableTienda`, `JefeEstacion`, `TipoFuncion`, `AsignacionFuncion`, `CondicionFuncion`, `CondicionCajero`, `CondicionExpendedor`, `CondicionResponsableTienda`, `CondicionJefeEstacion`, `DemostracionPersonal`); clientes y tarjetas (`Cliente`, `TarjetaFidelizacion`, `DemostracionClientes`); tienda (`Producto`, `ProductoEnvasado`, `ProductoGranel`, `ModalidadProducto`, `EstadoProducto`, `LineaTicket`, `DemostracionProductos`); proveedores (`Proveedor`, `AcuerdoSuministro`, `DemostracionProveedores`); campañas (`Campania`, `InscripcionCampania`, `DemostracionCampanias`); ventas (`Venta`, `LineaVenta`, `Cobro`, `EstadoVenta`, `MedioPago`, `DemostracionVentas`); devoluciones (`Devolucion`, `DemostracionDevoluciones`); incidencias (`Incidencia`, `EstadoIncidencia`, `DemostracionIncidencias`); además de `Validaciones`.
  El `Cliente` de este paquete es una clase nueva: no sustituye al `Cliente` del paquete por defecto que usan los almacenamientos CSV/JSON.
- `src/gasolinera/persistencia/`: `ConexionMySQL` y `ConexionSQLite` (fase 2). Solo abren y cierran conexiones; no ejecutan consultas de datos.
- `sql/`: scripts MySQL.

## Cómo se gestiona «El encargo»

| Requisito del encargo | Cómo se gestiona | Estado |
| --- | --- | --- |
| Trabajar sobre el proyecto actual | Se conservan `Main`, `Gasolinera`, `Cliente`, `Pago` y los almacenamientos CSV y JSON. No se han borrado ni reescrito. | Cumplido |
| La persistencia MySQL debe convivir con CSV y JSON | MySQL será una implementación más detrás de las interfaces existentes. CSV y JSON siguen funcionando y **no se sincronizan** entre sí. | Cumplido en el diseño; implementación en fase 2 |
| Revisar las interfaces existentes | `I_AlmacenamientoCliente` e `I_AlmacenamientoPago` **no se modifican**. Las futuras clases MySQL las implementarán tal cual. Si más adelante hiciera falta ampliarlas, se justificará y se probará en todas las implementaciones. | Revisado, sin cambios |
| Separar modelo, lógica y almacenamiento | `Gasolinera` coordina la aplicación a través de las interfaces. Las clases de `gasolinera.dominio` no leen ficheros ni ejecutan SQL. Los almacenamientos solo se encargan de guardar y consultar. | Cumplido |
| Registro automático de cambios de precio | Se hace con un **trigger en MySQL**, no en Java, en `02_triggers.sql` (apartado específico del enunciado). | Completo en el script; pendiente de ejecutar en MySQL real |
| No ejecutar consultas JDBC todavía | Hay drivers y `ConexionMySQL`/`ConexionSQLite`, pero solo abren conexiones. No hay DAO, `PreparedStatement` ni consultas de datos. | Cumplido: la fase 2 solo abre conexiones |

## Persistencia actual y futura

- `Main` usa JSON por defecto (`clientes.json` y `pagos.json`). Las implementaciones CSV siguen disponibles.
- `MigraCSVToJson` copia los datos de CSV a JSON sin borrar los originales; exige que los JSON de destino estén vacíos.
- Ya existe `gasolinera.persistencia` con `ConexionMySQL` y `ConexionSQLite`. Todavía no hay implementaciones MySQL de las interfaces ni cambios en `Main`.
- La configuración de MySQL se lee de `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`. No hay credenciales por defecto en el código: si falta alguna variable, la app muestra un error claro. No se guarda la contraseña en mensajes ni en Git.

## Fase 2: conexiones JDBC

### Clases nuevas

- `gasolinera.persistencia.ConexionMySQL`: constructor privado, `getConnection()` y `getResumenConfiguracion()`. Lee las tres variables de entorno con `System.getenv(...)` y no usa valores por defecto: URL, usuario y contraseña son obligatorios. Si falta alguno, lanza un error claro.
- `gasolinera.persistencia.ConexionSQLite`: usa `jdbc:sqlite:gasolinera.sqlite` en el directorio desde el que se ejecuta. Si el fichero no existe, lo crea vacío y ejecuta `PRAGMA foreign_keys = ON` en cada conexión, porque SQLite desactiva las claves foráneas de forma predeterminada. `getRutaArchivo()` devuelve la ruta absoluta.
- `gasolinera.dominio.DemostracionConexiones`: abre y cierra las dos conexiones con `try-with-resources` y muestra gestor, versión, driver, URL, `isValid`, auto-commit, la ruta absoluta del fichero SQLite y el valor del `PRAGMA`. Si MySQL falla, imprime el motivo, el `SQLState`, el código, el lugar (clase, método y línea), la pila y cómo corregirlo, y continúa con SQLite. Solo falla si falla SQLite.

Quien llama a `getConnection()` debe cerrar la conexión, por ejemplo:

```java
try (Connection conexion = ConexionMySQL.getConnection()) {
    // operaciones futuras
}
```

### Configurar las variables de entorno

Antes de ejecutar, define los valores de tu equipo. En PowerShell:

```text
$env:GASOLINERA_MYSQL_URL = "jdbc:mysql://localhost:3306/gasolinera_mysql"
$env:GASOLINERA_MYSQL_USER = "gasolinera"
$env:GASOLINERA_MYSQL_PASSWORD = "1234"
```

En IntelliJ IDEA: `Run > Edit Configurations > Environment variables`. No hay que editar el código: las clases ya leen las variables. Si no las defines, la conexión fallará con un mensaje indicando qué variable falta. Para comprobarlo en PowerShell: `echo $env:GASOLINERA_MYSQL_USER`.

### Comandos con Maven

Situados en esta carpeta:

```text
mvn clean compile
mvn -q exec:java -Dexec.mainClass=gasolinera.dominio.DemostracionConexiones
```

En este ordenador Maven no está instalado. La comprobación se ha hecho con `javac` y los dos JAR descargados en una carpeta temporal; el `pom.xml` queda preparado para cualquier otro dispositivo con Maven.

## Scripts SQL

Se ejecutan en este orden sobre un entorno vacío:

1. `sql/01_esquema.sql`: crea `gasolinera_mysql`, las tablas de estaciones (`estacion`, `configuracion_facturacion`, `surtidor`), de personal (`empleado`, `funcion`, `asignacion_funcion`, `condicion_cajero`, `condicion_expendedor`, `condicion_responsable_tienda`, `condicion_jefe_estacion`) , de clientes (`cliente`, `tarjeta_fidelizacion`), de tienda (`producto`), de proveedores (`proveedor`, `acuerdo_suministro`) y de campañas (`campania`, `inscripcion_campania`) y de ventas (`venta`, `linea_venta`, `cobro`, `devolucion`, `incidencia`). **Ya creado; todavía no ejecutado contra MySQL.**
2. `sql/02_triggers.sql`: trigger del historial de precios. Pendiente.
3. `sql/03_datos.sql`: datos de ejemplo. Pendiente.
4. `sql/04_comprobaciones.sql`: consultas y pruebas de restricciones. Pendiente.

Los scripts no desactivan claves foráneas.

### Cómo volver la base de pruebas a su estado inicial (RA2.e)

La base de pruebas es `gasolinera_mysql` (se configura por variables de entorno; no se guardan credenciales reales en Git).

Forma recomendada (utilidad Java):
1. Configura `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`.
2. Ejecuta `gasolinera.persistencia.PrepararBD` (o la opción `3` del menú).
3. La utilidad ejecuta en orden `sql/01_esquema.sql`, `sql/02_triggers.sql` y `sql/03_datos.sql`.

Qué hace el reset:
- `01_esquema.sql` ejecuta `DROP DATABASE IF EXISTS gasolinera_mysql;` y la vuelve a crear (borra tablas y datos de esa BD de pruebas).
- Después se recrean tablas, trigger y datos de ejemplo.

Si prefieres hacerlo a mano en MySQL, ejecuta los mismos scripts en ese orden sobre un entorno de pruebas. No uses este reset sobre una BD real.

## Compilación y demostración

En IntelliJ se puede ejecutar `Main`, `gasolinera.dominio.DemostracionEstaciones`, `gasolinera.dominio.DemostracionPersonal`, `gasolinera.dominio.DemostracionClientes`, `gasolinera.dominio.DemostracionProductos`, `gasolinera.dominio.DemostracionProveedores`, `gasolinera.dominio.DemostracionCampanias`, `gasolinera.dominio.DemostracionVentas`, `gasolinera.dominio.DemostracionDevoluciones`, `gasolinera.dominio.DemostracionIncidencias` o `gasolinera.dominio.DemostracionConexiones`. Desde una terminal, situados en esta carpeta:

```text
javac -encoding UTF-8 -cp "<carpeta de JARs>\mysql-connector-j-9.2.0.jar;<carpeta de JARs>\sqlite-jdbc-3.49.1.0.jar" -d out src/*.java src/gasolinera/dominio/*.java src/gasolinera/persistencia/*.java
java -cp out gasolinera.dominio.DemostracionEstaciones
java -cp out gasolinera.dominio.DemostracionPersonal
java -cp out gasolinera.dominio.DemostracionClientes
java -cp out gasolinera.dominio.DemostracionProductos
java -cp out gasolinera.dominio.DemostracionProveedores
java -cp out gasolinera.dominio.DemostracionCampanias
java -cp out gasolinera.dominio.DemostracionVentas
java -cp out gasolinera.dominio.DemostracionDevoluciones
java -cp out gasolinera.dominio.DemostracionIncidencias
java -cp "out;<carpeta de JARs>\mysql-connector-j-9.2.0.jar;<carpeta de JARs>\sqlite-jdbc-3.49.1.0.jar" gasolinera.dominio.DemostracionConexiones
```

Si solo quieres compilar el dominio de la fase 1, el comando antiguo sigue siendo válido: `javac -encoding UTF-8 -d out src/*.java src/gasolinera/dominio/*.java`. Las nueve demostraciones siguen funcionando igual.

La demostración de estaciones crea dos estaciones con su ficha de facturación y sus surtidores, reserva números de ticket y comprueba que se rechazan un número visible repetido, la retirada del último surtidor y una segunda ficha de facturación. La de personal se describe más abajo.

## El personal y la organización del trabajo

### Tablas SQL añadidas

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `empleado` | `id` (PK), `codigo` (único), `dni` (único), `nombre`, `telefono`, `email`, `fecha_incorporacion`, `estacion_id` (FK), `supervisor_id` (FK a `empleado`) | Identidad, antigüedad, adscripción actual y supervisor actual. |
| `funcion` | `id` (PK), `codigo` (único), `nombre` (único), `descripcion`, `tipo` | Catálogo de los cuatro tipos de función. `tipo` decide qué tabla de condiciones corresponde. |
| `asignacion_funcion` | `id` (PK), `empleado_id` (FK), `funcion_id` (FK), `desde`, `hasta` | Historial de periodos. `hasta = NULL` significa que sigue vigente. |
| `condicion_cajero` | `id` (PK), `asignacion_id` (FK única), `limite_devoluciones` | Límite autorizado de devoluciones de ese periodo. |
| `condicion_expendedor` | `id` (PK), `asignacion_id` (FK única), `numero_acreditacion`, `caducidad_acreditacion` | Acreditación para manipular combustibles. |
| `condicion_responsable_tienda` | `id` (PK), `asignacion_id` (FK única), `presupuesto_compras` | Presupuesto autorizado de compras. |
| `condicion_jefe_estacion` | `id` (PK), `asignacion_id` (FK única), `nivel_autorizacion` | Nivel para operaciones excepcionales. |

Todas son InnoDB con `utf8mb4`, PK `INT AUTO_INCREMENT` y `ON UPDATE RESTRICT ON DELETE RESTRICT` en las claves foráneas.

### Decisiones de diseño y justificación

- **Un solo `empleado` para toda la vida laboral.** El código, el DNI y la fecha de incorporación no cambian. La estación actual va en `empleado`, pero cada venta futura guardará su propia estación, así que cambiar de adscripción no reescribe el historial de ventas.
- **Al menos un medio de contacto.** Siguiendo tu criterio, `empleado` exige teléfono **o** email con un `CHECK`; `Empleado.setContacto(telefono, email)` aplica la misma regla en Java. Los dos no son obligatorios, pero no pueden faltar los dos.
- **Funciones como jerarquía Java.** `Funcion` es abstracta y guarda los datos comunes; `Cajero`, `Expendedor`, `ResponsableTienda` y `JefeEstacion` son subclases que devuelven su `TipoFuncion`. Así se pueden añadir funciones nuevas creando otra subclase, otro valor del enum y otra tabla de condiciones, sin meter campos vacíos en una asignación genérica.
- **Condiciones como jerarquía paralela.** `CondicionFuncion` es abstracta (`getId`, `getTipo`, `getResumen`) y cada subclase guarda solo su información: límite, acreditación, presupuesto o nivel. `Funcion.admiteCondicion(...)` impide, por ejemplo, asignar una condición de jefe a un cajero.
- **Una tabla de condiciones por tipo en SQL.** Cada asignación tiene como mucho una fila en su tabla correspondiente (`UNIQUE(asignacion_id)`). Es más clara que una tabla con muchas columnas opcionales y encaja con la jerarquía Java.
- **Periodos independientes.** `AsignacionFuncion` guarda desde, hasta y condición. Una persona puede tener varias funciones vigentes a la vez, abandonar una y recuperarla después con otra condición: se crea otro periodo y el antiguo queda intacto. También puede no tener ninguna función vigente, durante una incorporación o un cambio de responsabilidades.
- **Supervisión separada de las funciones.** `empleado.supervisor_id` es una FK a `empleado`, sin histórico en esta fase. No está en `asignacion_funcion`: supervisar no equivale a ser jefe, y la supervisión actual no cambia cuando cambia una función.
- **Sin solapamientos de la misma función.** `Empleado.asignarFuncion(...)` usa `AsignacionFuncion.seSolapaCon(...)`, que solo compara periodos del mismo `TipoFuncion`. Funciones distintas sí pueden solaparse.
- **Sin ciclos de supervisión.** `Empleado.setSupervisor(...)` rechaza la auto-supervisión y recorre la cadena de supervisores para rechazar ciclos indirectos.

### Reglas que MySQL no garantiza por sí solo

1. Que no existan periodos solapados de la misma función: el `CHECK` compara fechas de una fila, no de varias. Lo valida Java y se repetirá en la fase JDBC dentro de la transacción.
2. Que no haya ciclos indirectos de supervisión: el `CHECK` solo impide supervisarse a uno mismo.
3. Que cada asignación tenga la fila de condición de su tipo: no se puede exigir con FK entre cuatro tablas.

### Verificación de la demostración

`DemostracionPersonal` crea estaciones, catálogo de funciones y cinco empleados. Ana ejerce de cajera y expendedora a la vez; Luis fue jefe, pasó a responsable de tienda y volvió a ser jefe con otro nivel; Marta es cajera; un empleado no tiene funciones y otro tiene supervisor. Se comprueba que se rechazan cinco operaciones: un periodo de cajero solapado, supervisarse a sí mismo, un ciclo indirecto de supervisión, un empleado sin contacto y una condición que no corresponde a su función. Compila con Java 21 y termina sin errores.

## Los clientes y las tarjetas de fidelización

### Tablas SQL añadidas

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `cliente` | `id` (PK), `codigo` (único), `nombre`, `telefono`, `email`, `matricula` | Clientes registrados. El `codigo` es la referencia de negocio; `id` es la clave técnica. |
| `tarjeta_fidelizacion` | `id` (PK), `numero` (único), `fecha_emision`, `cliente_id` (único, nullable), `fecha_asignacion` (nullable) | Tarjetas de un lote, con titular opcional. |

Restricciones destacadas:

- `ck_cliente_contacto CHECK (telefono IS NOT NULL OR email IS NOT NULL)`.
- `uq_tarjeta_cliente UNIQUE (cliente_id)`: en MySQL varios `NULL` son permitidos, así que puede haber muchas tarjetas sin entregar, pero nunca dos tarjetas para el mismo cliente.
- `ck_tarjeta_estado`: si no hay titular, no hay fecha de asignación; si lo hay, la fecha de asignación está informada y no puede ser anterior a la de emisión.
- Las claves foráneas usan `ON UPDATE RESTRICT ON DELETE RESTRICT`, igual que en el resto del esquema.

### Decisiones de diseño y justificación

- **Criterio de contacto elegido:** al menos uno de los dos medios entre teléfono y email. Ninguno es obligatorio por separado, pero no se acepta que falten los dos. Así se puede localizar al cliente sin exigirle un dato que quizá no tiene. Es el mismo criterio que decidimos para los empleados, para no tener dos reglas distintas en el modelo. Está documentado con un comentario en `Cliente.setContacto(...)` y con otro en el script SQL.
- **Matrícula opcional:** el enunciado no la pide, pero la aplicación CSV/JSON original la usa para buscar clientes y comprobar matrículas repetidas. La conservamos como dato opcional para no perder esa funcionalidad. No forma parte del contacto.
- **Dos clases nuevas, sin tocar las originales:** `gasolinera.dominio.Cliente` y `TarjetaFidelizacion`. El `Cliente` del paquete por defecto y las interfaces `I_AlmacenamientoCliente` e `I_AlmacenamientoPago` siguen intactos.
- **Relación con referencia en ambos lados:** `Cliente.tarjeta` y `TarjetaFidelizacion.titular` se mantienen coherentes en `Cliente.asignarTarjeta(...)` y `Cliente.liberarTarjeta()`. Antes de asignar se comprueba que el cliente no tenga ya tarjeta y que la tarjeta no tenga ya titular, de modo que no queda un estado a medias si falla la validación.
- **Lotes sin clase adicional:** una tarjeta se crea con su número y su fecha de emisión, sin titular. Para registrar un lote basta con crear varias; no hace falta una clase `LoteTarjetas` que solo agruparía una lista.
- **Liberar y reasignar:** `Cliente.liberarTarjeta()` devuelve la tarjeta al estado «sin titular», y entonces puede entregarse a otro cliente con una fecha posterior. No se guarda un histórico de titulares porque el enunciado no lo exige.
- **Clientes anónimos:** una persona que compra sin registrarse no crea fila en `cliente`. Cuando se implementen las ventas, el ticket tendrá `cliente_id` nullable.

### Verificación de la demostración

`DemostracionClientes` crea tres clientes (uno con solo teléfono, otro con solo email y otro con ambos), registra un lote de tres tarjetas sin titular, entrega dos y comprueba que se rechazan cuatro operaciones: dar una segunda tarjeta a un cliente, asignar una tarjeta que ya tiene titular, asignar con fecha anterior a la emisión y crear un cliente sin ningún medio de contacto. Después libera una tarjeta y la reasigna a otro cliente. Compila con Java 21 y termina sin errores.

## La tienda y sus productos

### Tabla SQL añadida

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `producto` | `id` (PK), `referencia` (única), `descripcion`, `precio_venta`, `estado`, `modalidad`, `formato_envase`, `precision_pesada` | Catálogo de productos. `referencia` es la referencia comercial; `id` es la clave técnica. |

Restricciones destacadas:

- `ck_producto_precio CHECK (precio_venta > 0)`: el precio siempre está informado y es positivo.
- `ck_producto_estado CHECK (estado IN ('ACTIVO', 'RETIRADO'))`: un producto retirado se mantiene en el catálogo, no se borra.
- `ck_producto_modalidad CHECK (modalidad IN ('ENVASADO', 'GRANEL'))`: la modalidad es fija.
- `ck_producto_detalle`: si es envasado debe tener `formato_envase` y no `precision_pesada`; si es granel al revés.
- `ck_producto_precision`: la precisión de pesada, cuando existe, está entre 1 y 3 decimales.

### Decisiones de diseño y justificación

- **Jerarquía Java.** `Producto` es abstracto y guarda referencia, descripción, precio y estado. `ProductoEnvasado` añade el formato del envase; `ProductoGranel` añade los decimales de pesada. Así cada modalidad valida su cantidad a su manera sin llenar el proceso del ticket de condicionales.
- **Enums.** `ModalidadProducto` (`ENVASADO`, `GRANEL`) y `EstadoProducto` (`ACTIVO`, `RETIRADO`) se usan tanto en Java como, con los mismos nombres, en las columnas `VARCHAR` con `CHECK` del SQL.
- **Una sola tabla en MySQL.** Solo hay dos campos específicos y se controlan con un `CHECK`. Evita dos tablas 1:1 y un `JOIN` para algo tan pequeño; mantiene una única clave primaria autoincremental.
- **Precisión de pesada como número de decimales.** Por ejemplo, `2` admite kilogramos con centésimas. `ProductoGranel.validarCantidad(...)` usa `setScale(precision, RoundingMode.UNNECESSARY)`: si la cantidad tiene más decimales, falla. Es más sencillo que guardar un paso como `0.05 kg`.
- **Envasados:** se aceptan cantidades enteras, incluso escritas como `2.0`, pero se rechaza `1.5` con `stripTrailingZeros().scale() > 0`.
- **Redondeo común.** `Validaciones.redondearImporte(...)` aplica siempre `setScale(2, RoundingMode.HALF_UP)`, la convención que ya aparece en `CONTEXT.md`. Todos los importes del dominio pasarán por ahí.
- **Importe calculado una sola vez.** `Producto.calcularImporte(...)` es `final`: valida con el método abstracto de cada subclase, multiplica cantidad por precio y redondea. El mismo código sirve para unidades y para kilogramos.
- **`LineaTicket`.** Guarda producto, cantidad e importe. Su constructor llama a `producto.calcularImporte(cantidad)`; no pregunta por la modalidad. Si más adelante aparece otra modalidad, se añade una subclase de `Producto` sin tocar esta clase.
- **Referencias distintas:** dos productos del mismo alimento pueden tener referencias distintas (`FR-500` y `FR-1000`), porque la modalidad y el envase forman parte del producto.

### Verificación de la demostración

`DemostracionProductos` crea dos bolsas, un producto a granel y un producto retirado. Prepara tres líneas de ticket con el mismo proceso: `3 x 3.50 = 10.50`, `1.25 x 7.19 = 8.9875 → 8.99` y `2 x 2.00 = 4.00` (el producto retirado sigue siendo identificable). Comprueba que se rechazan cuatro operaciones: cantidad `1.5` en un envasado, cantidad `1.234` con precisión 2, precio cero y precisión de pesada cero. Compila con Java 21 y termina sin errores.

## Los proveedores del catálogo

### Tablas SQL añadidas

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `proveedor` | `id` (PK), `codigo` (único), `identificacion_fiscal` (única), `razon_social`, `telefono`, `email` | Proveedores que ya tienen algún acuerdo. |
| `acuerdo_suministro` | `id` (PK), `proveedor_id` (FK), `producto_id` (FK), `referencia_proveedor`, `precio_compra`, `plazo_entrega_dias` | Acuerdo vigente entre un proveedor y un producto. |

Restricciones destacadas:

- `ck_proveedor_contacto CHECK (telefono IS NOT NULL OR email IS NOT NULL)`: al menos un medio de contacto, igual que en clientes y empleados.
- `uq_acuerdo_proveedor_producto UNIQUE (proveedor_id, producto_id)`: no se duplica el acuerdo vigente de una pareja.
- `ck_acuerdo_precio CHECK (precio_compra > 0)` y `ck_acuerdo_plazo CHECK (plazo_entrega_dias > 0)`.
- Las claves foráneas usan `ON UPDATE RESTRICT ON DELETE RESTRICT`: no se borra un proveedor ni un producto que tenga acuerdos.

### Decisiones de diseño y justificación

- **Solo proveedores con acuerdo.** El catálogo no incluye contactos en negociación: en Java `estaCompleto()` devuelve `false` mientras la lista de acuerdos esté vacía. El alta se hace en varios pasos y solo se considera terminada cuando aparece el primer acuerdo.
- **Un acuerdo vigente por pareja.** No guardamos fechas ni indicador de vigencia porque el enunciado no exige historial: `uq_acuerdo_proveedor_producto` en SQL y `Proveedor.tieneAcuerdoCon(...)` en Java impiden duplicados. Si un producto se retira, se conserva su acuerdo como última referencia.
- **Relación en ambos lados.** `AcuerdoSuministro` guarda el proveedor y el producto y se registra en las listas de los dos. El constructor valida primero (duplicado, referencia, precio y plazo) y solo al final añade las referencias, para no dejar un estado a medias si falla algo. Las listas se devuelven con `Collections.unmodifiableList(...)`.
- **Protección del último acuerdo.** `AcuerdoSuministro.eliminar()` pregunta a los dos lados (`puedeEliminarAcuerdo(...)`) antes de borrar. Si el proveedor o el producto se quedaría sin acuerdos, lanza `IllegalStateException` con el mensaje «último acuerdo». Así se cumple lo mismo para proveedores que para productos retirados.
- **Contacto con el mismo criterio.** `Proveedor.setContacto(telefono, email)` es `final` y valida las dos variables a la vez: uno de los dos puede faltar, pero no los dos. Coincide con `ck_proveedor_contacto` y con la regla ya usada en `Cliente` y `Empleado`.
- **`BigDecimal` para el precio de compra.** Se reutiliza `Validaciones.cantidadPositiva(...)`; el plazo se valida con `Validaciones.enteroPositivo(...)`. Las mismas reglas están en los `CHECK` del SQL.

### Reglas que MySQL no garantiza por sí solo

Todo proveedor y todo producto deben tener al menos un acuerdo. Una FK no puede exigirlo porque el acuerdo se crea después de las dos filas. En Java lo comprueba `estaCompleto()` y `eliminar()`. En la fase JDBC se insertarán proveedor, producto y acuerdo en una sola transacción y solo se confirmará si ambos quedan completos. Está documentado como nota 8 en `01_esquema.sql`.

### Verificación de la demostración

`DemostracionProveedores` crea tres productos y tres proveedores, muestra que ninguno está completo antes de los acuerdos y que todos lo están después. Comprueba que se rechazan seis operaciones: un proveedor sin teléfono ni email, un acuerdo duplicado para la misma pareja, un precio de compra cero, la baja del único acuerdo de un producto, la baja del único acuerdo de otro producto y la baja del único acuerdo de un proveedor. Después da de baja un acuerdo que sí se puede eliminar y comprueba que el proveedor y el producto siguen completos. Compila con Java 21 y termina sin errores.

## Las campañas promocionales

### Tablas SQL añadidas

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `campania` | `id` (PK), `codigo` (único), `nombre`, `descripcion`, `fecha_inicio`, `fecha_fin` | Campañas con su periodo de validez. |
| `inscripcion_campania` | `id` (PK), `campania_id` (FK), `cliente_id` (FK), `fecha_inscripcion` | Inscripción de un cliente en una campaña, con la fecha en que se apuntó. |

Restricciones destacadas:

- `ck_campania_fechas CHECK (fecha_fin >= fecha_inicio)`: la fecha de fin puede igualar a la de inicio, pero no ser anterior.
- `uq_inscripcion_cliente_campania UNIQUE (campania_id, cliente_id)`: un cliente no se inscribe dos veces en la misma campaña.
- Las claves foráneas usan `ON UPDATE RESTRICT ON DELETE RESTRICT`. La de `cliente` exige que el cliente esté registrado; **no hay ninguna FK a tarjeta**, porque la tarjeta no es necesaria.

### Decisiones de diseño y justificación

- **Nombres sin ñ.** Las tablas se llaman `campania` e `inscripcion_campania` y la clase Java `Campania`. Así se evitan problemas de codificación en identificadores SQL; el significado es el mismo que en el enunciado.
- **No se exige contenido mínimo.** A diferencia de los proveedores, una campaña puede crearse sin inscritos y un cliente puede no inscribirse en ninguna. Por eso no hay ningún método `estaCompleto()` en este apartado.
- **Fechas juntas.** `Campania.setFechas(inicio, fin)` es `final` y valida las dos a la vez con el mismo criterio que `ck_campania_fechas`. Si se quiere ampliar una campaña, se cambian las dos fechas en una sola operación y no se puede dejar un estado inválido.
- **Una única comprobación de duplicados.** `Campania.inscribir(id, cliente, fecha)` delega en el constructor de `InscripcionCampania`. Ahí se comprueba `campania.tieneInscrito(cliente)` y, solo si pasa, la inscripción se apunta en la lista de la campaña y en la del cliente. Las dos listas se devuelven con `Collections.unmodifiableList(...)`.
- **Fecha de inscripción dentro del periodo.** Por decisión tuya se rechaza inscribirse antes del inicio o después del fin. Es una regla añadida que el enunciado no pedía; se guarda la fecha real de inscripción y no se inventa otra.
- **Sin baja ni descuentos.** Solo se gestiona el alta, que es lo que pide el enunciado. No hay `eliminar()` en `InscripcionCampania`, ni cálculo de descuentos ni motor de promociones.
- **Cliente registrado, tarjeta opcional.** La inscripción recibe un `Cliente` del dominio, así que no puede inscribirse alguien que no esté dado de alta. No se consulta `Cliente.getTarjeta()`: la demostración inscribe a Marta sin tarjeta para comprobarlo.

### Reglas que MySQL no garantiza por sí solo

La fecha de inscripción debe estar entre `fecha_inicio` y `fecha_fin` de la campaña. Un `CHECK` de `inscripcion_campania` no puede leer las fechas de otra tabla, así que lo valida `InscripcionCampania` y se repetirá en la fase JDBC. Está documentado como nota 9 en `01_esquema.sql`.

### Verificación de la demostración

`DemostracionCampanias` crea tres campañas (una sin inscritos) y tres clientes. Inscribe a Ana en dos campañas, a Luis en una y a Marta en otra, y muestra que Marta está inscrita sin tener tarjeta. Comprueba que se rechazan cinco operaciones: inscribir dos veces al mismo cliente, inscribir antes del inicio, inscribir después del fin, crear una campaña con la fecha de fin anterior a la de inicio y cambiar las fechas de una campaña dejándolas mal. Las inscripciones conservan su fecha (`2026-06-15`, `2026-07-02`, `2026-12-05` y `2026-12-20`). Compila con Java 21 y termina sin errores.

## Las ventas y sus pagos

### Tablas SQL añadidas

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `venta` | `id` (PK), `referencia_ticket` (única), `estacion_id` (FK), `empleado_id` (FK), `cliente_id` (FK nullable), `fecha_hora`, `estado`, `importe_total` | Ticket de tienda: dónde y quién lo registró, cliente opcional, estado del cobro y total copiado. |
| `linea_venta` | `id` (PK), `venta_id` (FK), `producto_id` (FK), `numero_orden`, `cantidad`, `precio_unitario`, `importe` | Línea del ticket con el precio y el importe realmente cobrados. |
| `cobro` | `id` (PK), `venta_id` (FK), `importe`, `fecha_hora`, `medio_pago` | Cobro parcial o total de una venta. |

Restricciones destacadas:

- `uq_venta_referencia UNIQUE (referencia_ticket)`: una referencia de ticket única en la empresa.
- `ck_venta_estado CHECK (estado IN ('BORRADOR', 'PENDIENTE_PAGO', 'PAGADA'))` y `ck_venta_importe CHECK (importe_total >= 0)`.
- `cliente_id` es nullable: una compra anónima no crea fila en `cliente` ni inventa un cliente genérico.
- `uq_linea_venta_orden UNIQUE (venta_id, numero_orden)`: dentro de un ticket no se repite el orden.
- `ck_linea_venta_cantidad`, `ck_linea_venta_precio` y `ck_linea_venta_importe`: todos mayores que cero.
- `ck_cobro_medio CHECK (medio_pago IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA'))`.
- Las claves foráneas usan `ON UPDATE RESTRICT ON DELETE RESTRICT`: no se borra una venta con líneas ni cobros.

### Decisiones de diseño y justificación

- **Cobro nuevo, `Pago` intacto.** Por decisión tuya, `Pago` (`id`, `cliente`, `fecha`, `importe`, `litros`, `combustible`) sigue siendo de combustible y lo usan los almacenamientos CSV y JSON. `Cobro` es una clase nueva de tienda con venta, importe, fecha y hora y medio de pago. No se reinterpretan los pagos antiguos y las interfaces `I_AlmacenamientoCliente` e `I_AlmacenamientoPago` siguen sin cambios.
- **Tres estados.** Decisión tuya: `Venta` nace en `BORRADOR`; `registrar()` exige al menos una línea y pasa a `PENDIENTE_PAGO`; `confirmarPago()` exige que la suma de cobros iguale el total y pasa a `PAGADA`. Un carrito vacío se queda en borrador, así que todavía no es una venta registrada (nota 10 del script).
- **Total copiado en la venta.** Decisión tuya: `importeTotal` se calcula al registrar y se guarda en la venta. Comparar los cobros con ese total es directo y no depende de lo que pase después en el catálogo.
- **`LineaVenta`, no `LineaTicket`.** Decisión tuya: `LineaTicket` sigue siendo una vista previa que usa el precio vigente; `LineaVenta` guarda su propio `precioUnitario` e `importe`. Si el catálogo cambia, los tickets anteriores no se recalculan y no se busca un precio antiguo en un historial.
- **Un número de orden por ticket.** `Venta.agregarLinea(...)` comprueba `tieneLineaConOrden(...)` y solo permite líneas en `BORRADOR`. En SQL lo garantiza `uq_linea_venta_orden`.
- **Venta anónima.** El constructor acepta `cliente == null` y `getResumen()` muestra «anónimo». En la tabla, `cliente_id` admite `NULL`.
- **Cobros parciales y tres medios.** `registrarCobro(...)` solo admite cobros con la venta pendiente; `totalCobrado()` los suma y `getImportePendiente()` muestra lo que falta. Decisión tuya: `MedioPago` tiene `EFECTIVO`, `TARJETA` y `TRANSFERENCIA`, con el mismo `CHECK` en SQL.
- **Código sencillo.** Solo se añaden getters y métodos de consulta necesarios; no hay historial de estados ni borrado de ventas, porque el enunciado no lo pide.

### Reglas que MySQL no garantiza por sí solo

10. Una venta registrada debe tener al menos una línea y los números de orden no deben repetirse. La `UNIQUE` cubre lo segundo; `Venta.registrar()` comprueba lo primero y la fase JDBC insertará venta y líneas en una sola transacción.
11. Al confirmar el pago, la suma de cobros debe coincidir con el importe total. Lo valida `Venta.confirmarPago()` y se repetirá dentro de la transacción JDBC.

### Verificación de la demostración

`DemostracionVentas` crea una venta con cliente y dos líneas (`2 x 3.50 = 7.00` y `1.25 x 7.19 = 8.99`, total `15.99 €`), una venta vacía y una venta anónima. Después cambia los precios del catálogo y comprueba que el ticket sigue con `15.99 €`. Comprueba que se rechazan cuatro operaciones: registrar la venta vacía («al menos una línea»), repetir «número de orden», confirmar el pago sin coincidir («debe coincidir») y cobrar una vez «ya está pagada». Termina con la venta `PAGADA` y dos cobros (`10.00` en efectivo y `5.99` con tarjeta), y con la venta anónima pagada por transferencia. Compila con Java 21 y termina sin errores.

## Las devoluciones

### Tabla SQL añadida

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `devolucion` | `id` (PK), `linea_venta_id` (FK), `empleado_id` (FK), `cantidad`, `motivo`, `fecha_hora`, `importe_reintegrado`, `apta_venta` | Devolución de una línea concreta, con quién la gestionó y cuánto se reintegró. |

Restricciones destacadas:

- `ck_devolucion_cantidad CHECK (cantidad > 0)` y `ck_devolucion_importe CHECK (importe_reintegrado >= 0)`.
- `apta_venta TINYINT(1) NOT NULL DEFAULT 0`: si el producto se puede volver a vender.
- Las claves foráneas usan `ON UPDATE RESTRICT ON DELETE RESTRICT`. No hay una tabla de cabecera: cada línea devuelta genera su propia fila.

### Decisiones de diseño y justificación

- **Sobre una línea, sin documento agrupador.** `Devolucion` apunta a una `LineaVenta` concreta y a un `Empleado`. No hay clase ni tabla «devolución global», porque el enunciado no la exige.
- **Solo ventas pagadas.** El constructor comprueba `linea.getVenta().getEstado() == PAGADA`. Una venta pendiente de pago no admite devoluciones.
- **Acumulado en la línea.** Decisión tuya: `LineaVenta` guarda sus devoluciones y ofrece `cantidadDevuelta()`, `importeReintegrado()` y `puedeDevolver(cantidad)`. Así varias devoluciones parciales sucesivas nunca superan la cantidad comprada (nota 12 del script).
- **Reintegro proporcional con tope.** Decisión tuya: `cantidad × precioUnitario` usando el precio cobrado en la venta, redondeo `HALF_UP` a 2 decimales con `Validaciones.redondearImporte(...)` y un `min(...)` con el importe que aún queda por reintegrar en la línea. En el ejemplo, `1.25 kg` a `7.19 €` son `8.99 €`: las devoluciones reintegran `3.60`, `2.16` y `3.23`. La última sería `3.24` por redondeo, pero solo quedaban `3.23`.
- **`validarCantidad(...)` pasa a pública.** Decisión tuya: solo cambia la visibilidad en `Producto`, `ProductoEnvasado` y `ProductoGranel`, sin tocar la lógica. Devolución y `LineaVenta` reutilizan la misma regla: enteros para envasados y los decimales de `precision_pesada` para graneles.
- **La línea original no se modifica.** La devolución se apunta en la lista de la línea, pero `cantidad`, `precioUnitario` e `importe` siguen siendo los de la venta. `aptaParaVenta` queda guardado por separado.

### Reglas que MySQL no garantiza por sí solo

12. La cantidad total devuelta no puede superar la comprada y el reintegro nunca supera el importe pendiente de la línea. Lo comprueban `LineaVenta` y `Devolucion` en Java; las operaciones simultáneas se abordarán en una fase posterior (documentado como nota 12 en `01_esquema.sql`).

### Verificación de la demostración

`DemostracionDevoluciones` prepara una venta pagada con un granel (`1.25 kg` a `7.19 €`) y una bolsa (`2 x 3.50 €`), cambia los precios del catálogo después y registra cuatro devoluciones: tres parciales del granel (`0.50`, `0.30` y `0.45 kg`) y una de `1` bolsa. Comprueba que se rechazan tres operaciones: devolver «más de lo comprado», devolver media bolsa (la cantidad debe ser «entero») y devolver de una «venta pagada» (una venta que aún no lo está). El granel reintegra `3.60 + 2.16 + 3.23 = 8.99 €`, su línea sigue con `1.25 kg` a `7.19 €` y las bolsas devueltas se marcan como aptas para vender. Compila con Java 21 y termina sin errores.

## Las incidencias de trabajo

### Tabla SQL añadida

| Tabla | Columnas | Para qué sirve |
| --- | --- | --- |
| `incidencia` | `id` (PK), `referencia` (única), `estacion_id` (FK), `empleado_responsable_id` (FK nullable), `descripcion`, `fecha_hora_apertura`, `estado` | Incidencia de una estación con su responsable actual. |

Restricciones destacadas:

- `uq_incidencia_referencia UNIQUE (referencia)`: referencia única, igual que en los tickets.
- `ck_incidencia_estado CHECK (estado IN ('ABIERTA', 'EN_CURSO', 'RESUELTA'))`.
- `ck_incidencia_responsable`: con estado `ABIERTA` no hay responsable; con `EN_CURSO` o `RESUELTA` tiene que haberlo.
- Las claves foráneas usan `ON UPDATE RESTRICT ON DELETE RESTRICT`.

### Decisiones de diseño y justificación

- **Tres estados.** Decisión tuya: `EstadoIncidencia` tiene `ABIERTA`, `EN_CURSO` y `RESUELTA`. Se abre sin responsable; `asignarResponsable(...)` pasa a `EN_CURSO`; `resolver()` pasa a `RESUELTA`. `liberarResponsable()` devuelve la incidencia a `ABIERTA` y sin responsable.
- **Solo el responsable actual.** Hay un único campo `responsable`. Si se cambia de persona, la anterior se sustituye: no se guarda un histórico porque el enunciado no lo pide. Tampoco se confunde con el supervisor ni con las funciones del personal.
- **El responsable trabaja en la misma estación.** Decisión tuya: `asignarResponsable(...)` compara `responsable.getEstacion() == estacion`. Una FK no puede comparar dos tablas sin un trigger (nota 13 del script).
- **Al resolver se conserva.** Decisión tuya: `resolver()` no toca el responsable, así queda constancia de quién la atendió. Solo se puede cambiar o liberar el responsable mientras la incidencia no esté resuelta; las dos operaciones lanzan «ya está resuelta» después.
- **Sin baja de incidencias.** No hay método para eliminarlas: se cierran con `resolver()`, igual que no se borran las ventas.

### Reglas que MySQL no garantiza por sí solo

13. El responsable de una incidencia debe trabajar en la misma estación. SQL no puede comparar dos FK sin trigger: lo valida `Incidencia.asignarResponsable()` (documentado como nota 13 en `01_esquema.sql`).

### Verificación de la demostración

`DemostracionIncidencias` crea dos estaciones y tres empleados, y abre dos incidencias en la estación Centro sin responsable. Comprueba que se rechazan tres operaciones: resolver «no tiene responsable», asignar a un empleado que «debe trabajar en la estación» y volver a asignar o liberar una incidencia «ya está resuelta». Asigna a Ana, cambia a Marta, resuelve y comprueba que el responsable final sigue siendo Marta. Después libera la otra incidencia y la deja abierta. Compila con Java 21 y termina sin errores.

## Comprobación de que CSV y JSON siguen funcionando

Se ha ejecutado un programa temporal **fuera del proyecto** que trabaja sobre copias de los ficheros en una carpeta temporal:

- CSV: lee 5 clientes y 4 pagos; la búsqueda de «Alvaro» devuelve 1 resultado; la matrícula `1234ABC` existe; el cliente con id 4 es `maria`.
- JSON: los ficheros del proyecto están vacíos. Sobre copias vacías se da de alta 1 cliente y 1 pago con importe 12.34, y se vuelven a leer correctamente.
- Los hashes SHA256 de `clientes.csv`, `pagos.csv`, `clientes.json` y `pagos.json` del proyecto son idénticos antes y después de la comprobación.

También se ha compilado todo el proyecto con Java 21 y se han ejecutado las nueve demostraciones (`DemostracionEstaciones`, `DemostracionPersonal`, `DemostracionClientes`, `DemostracionProductos`, `DemostracionProveedores`, `DemostracionCampanias`, `DemostracionVentas`, `DemostracionDevoluciones` y `DemostracionIncidencias`) sin errores.

## Pendiente

- Ejecutar `01_esquema.sql`, `02_triggers.sql`, `03_datos.sql` y `04_comprobaciones.sql` en un MySQL real y leer los resultados.
- Crear los DAO y las implementaciones MySQL de `I_AlmacenamientoCliente` e `I_AlmacenamientoPago`, y conectarlos a `Main`, siguiendo las tres operaciones de `docs/08_operaciones_jdbc_futuras.md`.
- Repetir dentro de las transacciones JDBC las reglas que MySQL no garantiza por sí solo (alta conjunta, último surtidor, etc.), documentadas en `docs/07_reglas_de_negocio.md`.
- Migrar los datos CSV/JSON a MySQL conservando los ficheros originales.
