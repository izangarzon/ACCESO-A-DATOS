# Gasolinera desde cero

Práctica de 2.º DAM de Acceso a Datos. Parte de la aplicación de clientes y pagos (CSV y JSON) y amplía el modelo para gestionar la tienda y la actividad diaria de las estaciones.

Esta es la **fase 1**: diseño relacional, clases del dominio y registro automático de cambios de precio en MySQL. Las consultas y las operaciones de persistencia desde Java se dejan para la fase siguiente.

## Requisitos

- Java 21.
- MySQL 8.0.16 o posterior, porque el esquema usa restricciones `CHECK`.
- Un cliente MySQL que admita `DELIMITER` para ejecutar los scripts.
- IntelliJ IDEA es opcional. Todavía no hay `pom.xml` ni dependencias Maven, porque en esta fase no se ejecuta JDBC desde Java.

## Organización del proyecto

- `src/`: aplicación original en el paquete por defecto (`Main`, `Gasolinera`, `Cliente`, `Pago`, interfaces y almacenamientos CSV/JSON).
- `src/gasolinera/dominio/`: modelo nuevo de la ampliación. Estaciones (`Estacion`, `ConfiguracionFacturacion`, `Surtidor`, `TipoCombustible`, `EstadoServicio`, `DemostracionEstaciones`); personal (`Empleado`, `Funcion`, `Cajero`, `Expendedor`, `ResponsableTienda`, `JefeEstacion`, `TipoFuncion`, `AsignacionFuncion`, `CondicionFuncion`, `CondicionCajero`, `CondicionExpendedor`, `CondicionResponsableTienda`, `CondicionJefeEstacion`, `DemostracionPersonal`); clientes y tarjetas (`Cliente`, `TarjetaFidelizacion`, `DemostracionClientes`); tienda (`Producto`, `ProductoEnvasado`, `ProductoGranel`, `ModalidadProducto`, `EstadoProducto`, `LineaTicket`, `DemostracionProductos`); proveedores (`Proveedor`, `AcuerdoSuministro`, `DemostracionProveedores`); campañas (`Campania`, `InscripcionCampania`, `DemostracionCampanias`); además de `Validaciones`.
  El `Cliente` de este paquete es una clase nueva: no sustituye al `Cliente` del paquete por defecto que usan los almacenamientos CSV/JSON.
- `src/gasolinera/persistencia/`: espacio reservado para la fase JDBC. Todavía no existe.
- `sql/`: scripts MySQL.

## Cómo se gestiona «El encargo»

| Requisito del encargo | Cómo se gestiona | Estado |
| --- | --- | --- |
| Trabajar sobre el proyecto actual | Se conservan `Main`, `Gasolinera`, `Cliente`, `Pago` y los almacenamientos CSV y JSON. No se han borrado ni reescrito. | Cumplido |
| La persistencia MySQL debe convivir con CSV y JSON | MySQL será una implementación más detrás de las interfaces existentes. CSV y JSON siguen funcionando y **no se sincronizan** entre sí. | Cumplido en el diseño; implementación en fase 2 |
| Revisar las interfaces existentes | `I_AlmacenamientoCliente` e `I_AlmacenamientoPago` **no se modifican**. Las futuras clases MySQL las implementarán tal cual. Si más adelante hiciera falta ampliarlas, se justificará y se probará en todas las implementaciones. | Revisado, sin cambios |
| Separar modelo, lógica y almacenamiento | `Gasolinera` coordina la aplicación a través de las interfaces. Las clases de `gasolinera.dominio` no leen ficheros ni ejecutan SQL. Los almacenamientos solo se encargan de guardar y consultar. | Cumplido |
| Registro automático de cambios de precio | Se hará con un **trigger en MySQL**, no en Java, en `02_triggers.sql` (apartado específico del enunciado). | Pendiente de su apartado |
| No ejecutar consultas JDBC todavía | No se añade driver, ni `ConexionMySQL`, ni métodos de inserción/consulta desde Java. | Cumplido |

## Persistencia actual y futura

- `Main` usa JSON por defecto (`clientes.json` y `pagos.json`). Las implementaciones CSV siguen disponibles.
- `MigraCSVToJson` copia los datos de CSV a JSON sin borrar los originales; exige que los JSON de destino estén vacíos.
- En la fase 2 se creará `gasolinera.persistencia` con `ConexionMySQL` y las implementaciones de las interfaces. `Main` elegirá qué implementación usar.
- La configuración de la conexión se hará con las variables de entorno `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`. No se guardarán credenciales en el código ni en el repositorio.

## Scripts SQL

Se ejecutan en este orden sobre un entorno vacío:

1. `sql/01_esquema.sql`: crea `gasolinera_mysql`, las tablas de estaciones (`estacion`, `configuracion_facturacion`, `surtidor`), de personal (`empleado`, `funcion`, `asignacion_funcion`, `condicion_cajero`, `condicion_expendedor`, `condicion_responsable_tienda`, `condicion_jefe_estacion`) , de clientes (`cliente`, `tarjeta_fidelizacion`), de tienda (`producto`), de proveedores (`proveedor`, `acuerdo_suministro`) y de campañas (`campania`, `inscripcion_campania`). **Ya creado; todavía no ejecutado contra MySQL.**
2. `sql/02_triggers.sql`: trigger del historial de precios. Pendiente.
3. `sql/03_datos.sql`: datos de ejemplo. Pendiente.
4. `sql/04_comprobaciones.sql`: consultas y pruebas de restricciones. Pendiente.

Los scripts no desactivan claves foráneas.

## Compilación y demostración

En IntelliJ se puede ejecutar `Main`, `gasolinera.dominio.DemostracionEstaciones`, `gasolinera.dominio.DemostracionPersonal`, `gasolinera.dominio.DemostracionClientes`, `gasolinera.dominio.DemostracionProductos`, `gasolinera.dominio.DemostracionProveedores` o `gasolinera.dominio.DemostracionCampanias`. Desde una terminal, situados en esta carpeta:

```text
javac -encoding UTF-8 -d out src/*.java src/gasolinera/dominio/*.java
java -cp out gasolinera.dominio.DemostracionEstaciones
java -cp out gasolinera.dominio.DemostracionPersonal
java -cp out gasolinera.dominio.DemostracionClientes
java -cp out gasolinera.dominio.DemostracionProductos
java -cp out gasolinera.dominio.DemostracionProveedores
java -cp out gasolinera.dominio.DemostracionCampanias
```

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

## Comprobación de que CSV y JSON siguen funcionando

Se ha ejecutado un programa temporal **fuera del proyecto** que trabaja sobre copias de los ficheros en una carpeta temporal:

- CSV: lee 5 clientes y 4 pagos; la búsqueda de «Alvaro» devuelve 1 resultado; la matrícula `1234ABC` existe; el cliente con id 4 es `maria`.
- JSON: los ficheros del proyecto están vacíos. Sobre copias vacías se da de alta 1 cliente y 1 pago con importe 12.34, y se vuelven a leer correctamente.
- Los hashes SHA256 de `clientes.csv`, `pagos.csv`, `clientes.json` y `pagos.json` del proyecto son idénticos antes y después de la comprobación.

También se ha compilado todo el proyecto con Java 21 y se han ejecutado `DemostracionEstaciones`, `DemostracionPersonal`, `DemostracionClientes`, `DemostracionProductos`, `DemostracionProveedores` y `DemostracionCampanias` sin errores.

## Pendiente

- Resto de apartados del modelo relacional y de las clases Java.
- Ejecutar `01_esquema.sql` en MySQL para comprobar que las restricciones funcionan en la Base de Datos real.
- `02_triggers.sql`, `03_datos.sql` y `04_comprobaciones.sql`.
- Implementación de las reglas que no garantizan por sí solas las restricciones SQL (alta conjunta, último surtidor, etc.).
- Persistencia MySQL en la fase 2: driver, conexión e implementaciones de las interfaces.
