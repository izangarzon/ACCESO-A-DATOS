# Justificación del modelo Java y su correspondencia con MySQL

Este documento explica cómo se representan en Java las tablas de
`sql/01_esquema.sql`, qué decisiones se tomaron para las asociaciones y las
jerarquías y cómo se conservarán los datos en MySQL. El diccionario completo de
columnas está en `02_modelo_relacional_y_diccionario.md`.

## 1. Criterios comunes

1. **Modelo, lógica y almacenamiento separados.** Las clases de
   `gasolinera.dominio` no abren conexiones ni ejecutan SQL. Solo validan y
   relacionan objetos. La persistencia se añadirá en `gasolinera.persistencia`
   en la fase 2.
2. **Clave técnica y código de negocio.** Todas las clases guardan un `int id`
   que corresponde a la clave `AUTO_INCREMENT`. Los códigos de negocio
   (`codigo`, `referencia`, `numero`, `referenciaTicket`) son atributos
   `final` y tienen un `UNIQUE` en MySQL. Así el usuario identifica las filas
   por un código estable y la base usa un entero para las relaciones.
3. **Referencias por objeto, no por número.** Por ejemplo, `Surtidor` guarda
   una `Estacion`, no un `int estacionId`; `LineaVenta` guarda su `Venta` y su
   `Producto`. En MySQL esas referencias se convierten en claves foráneas.
   Cuando la asociación es opcional, el atributo puede ser `null`
   (`Venta.cliente`, `Empleado.supervisor`, `Incidencia.responsable`).
4. **Listas en el lado que compone.** `Estacion.surtidores`,
   `Empleado.asignaciones`, `Venta.lineas`, `LineaVenta.devoluciones`, etc.
   Se rellenan con métodos que mantienen la coherencia en los dos lados y se
   devuelven con `Collections.unmodifiableList(...)`. En MySQL no hay listas:
   se obtienen con una consulta por la FK.
5. **Tipos de Java y tipos de MySQL.**
   `String` se guarda en `VARCHAR`; `int` en `INT`; `BigDecimal` en
   `DECIMAL`; `LocalDate` en `DATE`; `LocalDateTime` en `DATETIME`;
   `boolean` en `TINYINT(1)`. Los enumerados (`EstadoVenta`, `MedioPago`,
   `TipoCombustible`, `EstadoServicio`, `ModalidadProducto`, `EstadoProducto`,
   `TipoFuncion`, `EstadoIncidencia`) se guardan como `VARCHAR` con `CHECK`,
   usando exactamente los mismos nombres.
6. **Importes con `BigDecimal`.** Nunca `double`. Todos los cálculos pasan por
   `Validaciones.redondearImporte(...)`, que aplica `HALF_UP` a dos decimales,
   igual que `DECIMAL(12,2)` en MySQL.
7. **Cantidades con tres decimales.** `LineaVenta.cantidad` y
   `Devolucion.cantidad` admiten gramos; en MySQL son `DECIMAL(12,3)`.

## 2. Correspondencia clase - tabla

| Clase Java | Representación en MySQL | Observaciones |
| --- | --- | --- |
| `Estacion` | `estacion` | Una fila por estación. |
| `ConfiguracionFacturacion` | `configuracion_facturacion` | 1:1 con estación; `estacion_id` es `UNIQUE`. |
| `Surtidor` | `surtidor` | `estacion_id` es la FK; `TipoCombustible` y `EstadoServicio` van a `VARCHAR` con `CHECK`. |
| `Empleado` | `empleado` | `supervisor_id` es una FK a la propia tabla. La lista `asignaciones` no es una columna. |
| `Funcion` (abstracta) | `funcion` | Una fila de catálogo. El tipo real se deduce de la subclase y se guarda en `funcion.tipo`. |
| `Cajero`, `Expendedor`, `ResponsableTienda`, `JefeEstacion` | `funcion` con `tipo` distinto | No son tablas distintas: son cuatro especializaciones del mismo catálogo. |
| `AsignacionFuncion` | `asignacion_funcion` | Periodo con `desde` y `hasta`; `hasta NULL` significa vigente. |
| `CondicionFuncion` (abstracta) | Una de las cuatro tablas de condición | La subclase decide la tabla. |
| `CondicionCajero` | `condicion_cajero` | `limite_devoluciones`. |
| `CondicionExpendedor` | `condicion_expendedor` | `numero_acreditacion` y `caducidad_acreditacion`. |
| `CondicionResponsableTienda` | `condicion_responsable_tienda` | `presupuesto_compras`. |
| `CondicionJefeEstacion` | `condicion_jefe_estacion` | `nivel_autorizacion`. |
| `Cliente` | `cliente` | El `Cliente` del paquete por defecto no se toca ni se mapea aquí. |
| `TarjetaFidelizacion` | `tarjeta_fidelizacion` | `cliente_id` y `fecha_asignacion` admiten `NULL`. |
| `Producto` (abstracta) | `producto` | Una sola tabla con `modalidad` y los dos campos específicos. |
| `ProductoEnvasado` | `producto` con `modalidad = 'ENVASADO'` | Usa `formato_envase`; `precision_pesada` queda `NULL`. |
| `ProductoGranel` | `producto` con `modalidad = 'GRANEL'` | Usa `precision_pesada`; `formato_envase` queda `NULL`. |
| `LineaTicket` | Sin tabla | Es una vista previa de la compra; usa el precio vigente y no se guarda. |
| `Proveedor` | `proveedor` | La lista `acuerdos` se obtiene por la FK de `acuerdo_suministro`. |
| `AcuerdoSuministro` | `acuerdo_suministro` | N:M entre proveedor y producto con atributos propios. |
| `Campania` | `campania` | La lista `inscripciones` se obtiene por la FK. |
| `InscripcionCampania` | `inscripcion_campania` | N:M entre cliente y campaña con `fecha_inscripcion`. |
| `Venta` | `venta` | `cliente` puede ser `null`; el estado usa `EstadoVenta`. |
| `LineaVenta` | `linea_venta` | Guarda el precio y el importe cobrados, no los vigentes. |
| `Cobro` | `cobro` | Es de tienda y no sustituye a `Pago` (combustible, CSV/JSON). |
| `Devolucion` | `devolucion` | Apunta a una `LineaVenta`, no a la venta completa. |
| `Incidencia` | `incidencia` | `responsable` puede ser `null` al abrir. |
| `CambioPrecio` | `historial_precio` | Solo lectura: lo escribe el trigger, no la aplicación. |
| `Validaciones` | Sin tabla | Utilidades de validación y redondeo. |
| `Pago` (paquete por defecto) | Sin tabla en esta fase | Sigue en CSV/JSON; no se reinterpreta como `cobro`. |

## 3. Asociaciones y cardinalidades

- **1:1 estación-ficha.** `Estacion.configurarFacturacion(...)` exige que la
  ficha apunte a esa estación y no permite una segunda. En MySQL,
  `UNIQUE(estacion_id)` impide compartirla y la FK impide que apunte a otra.
- **1:N estación-surtidor.** `Estacion.agregarSurtidor(...)` comprueba que el
  surtidor pertenece a la estación y que el número visible no se repite;
  `quitarSurtidor(...)` impide dejar la estación sin equipos. La primera regla
  se repite en SQL con `UNIQUE(estacion_id, numero_visible)`; la segunda queda
  pendiente porque una FK no puede contar hijos.
- **1:N estación-empleado.** El empleado guarda su estación actual. Las ventas
  guardan además su propia estación, así que un traslado no reescribe tickets.
- **Autorrelación de supervisión.** `Empleado.setSupervisor(...)` rechaza la
  auto-supervisión y recorre la cadena para rechazar ciclos. En SQL,
  `ck_empleado_no_se_supervisa` solo cubre el caso directo; el ciclo indirecto
  es una regla pendiente.
- **N:M empleado-función.** `AsignacionFuncion` guarda el empleado, la función,
  las fechas y la condición. `Empleado.asignarFuncion(...)` comprueba que la
  condición corresponde al tipo de función y que no se solapa con otro periodo
  de la misma función. La primera comprobación no tiene FK posible; la segunda
  tampoco, porque un `CHECK` no ve otras filas.
- **1:0..1 asignación-condición.** En Java la condición es un objeto dentro de
  la asignación. En SQL es una fila en una de las cuatro tablas, con
  `UNIQUE(asignacion_id)`. La correspondencia tipo-tabla la garantiza la
  aplicación, no la base.
- **1:0..1 cliente-tarjeta.** `Cliente.asignarTarjeta(...)` y
  `TarjetaFidelizacion` mantienen la referencia en los dos lados.
  `UNIQUE(cliente_id)` permite muchas tarjetas sin titular y como máximo una
  por cliente.
- **N:M proveedor-producto.** `AcuerdoSuministro` se registra en las listas de
  los dos objetos. La pareja es única en SQL y en Java
  (`Proveedor.tieneAcuerdoCon(...)`).
- **N:M campaña-cliente.** `Campania.inscribir(...)` delega en el constructor
  de `InscripcionCampania`, que comprueba duplicados y fechas. La pareja es
  única en SQL.
- **1:N venta-línea y venta-cobro.** `Venta` es el agregado: añade líneas solo
  en `BORRADOR`, las numera, calcula el total al registrar y admite cobros
  mientras está pendiente. En SQL, la venta y sus hijos se insertan en una
  misma transacción.
- **1:N línea-devolución.** `LineaVenta` acumula las devoluciones y ofrece
  `cantidadDevuelta()`, `importeReintegrado()`, `puedeDevolver(...)` y
  `calcularReintegro(...)`. La devolución no modifica la línea original.
- **1:N estación/empleado-incidencia.** `Incidencia.asignarResponsable(...)`
  exige que el empleado trabaje en la misma estación y cambia el estado a
  `EN_CURSO`. Esa comparación entre dos tablas no se puede hacer con un `CHECK`.

## 4. Jerarquías

### 4.1 Personal: catálogo, periodo y condición

Se eligió **no** meter todos los campos de todas las funciones en una sola
tabla. El modelo tiene:

- un catálogo `funcion`, con `tipo`;
- un historial de periodos `asignacion_funcion`;
- una tabla de condición por tipo.

En Java, `Funcion` es abstracta y cada subclase devuelve su `TipoFuncion`. Lo
mismo ocurre con `CondicionFuncion`. Así se pueden añadir funciones nuevas con
una subclase, un valor de enum y una tabla, sin llenar de columnas opcionales
una asignación genérica. El coste es que la aplicación debe crear la asignación
y su condición a la vez; por eso es una regla pendiente y se resolverá con una
transacción JDBC.

### 4.2 Productos: una tabla con modalidad

Aquí se eligió lo contrario: **una sola tabla `producto`**. Solo hay dos datos
específicos (`formato_envase` y `precision_pesada`) y la modalidad nunca cambia.
Dos tablas 1:1 obligarían a un `JOIN` para algo muy pequeño. En Java se mantiene
la jerarquía `Producto` -> `ProductoEnvasado` / `ProductoGranel` porque cada una
valida la cantidad a su manera:

- envasado: unidades enteras;
- granel: decimales hasta `precision_pesada`.

El `CHECK ck_producto_detalle` reproduce en SQL que cada modalidad informe solo
su campo. La validación de la cantidad concreta de una línea no se puede hacer
con un `CHECK` genérico, porque depende de la modalidad del producto: la hace
`Producto.validarCantidad(...)` y deberá repetirse en JDBC.

## 5. Clases que no son tablas y tablas que no son clases

- **`LineaTicket` no se guarda.** Es una previsualización que calcula el importe
  con el precio vigente. Al cerrar la venta se crea una `LineaVenta`, que
  conserva el precio cobrado. Por eso un cambio de precio no reescribe tickets
  antiguos.
- **`CambioPrecio` no se escribe desde Java.** Es la lectura de
  `historial_precio`. No tiene setters ni borrado: las filas las crea el trigger.
- **`Pago` no se convierte en `cobro`.** `Pago` sigue siendo el pago de
  combustible de CSV/JSON, con sus campos antiguos. `Cobro` es información
  nueva de la tienda. No se transforman los registros antiguos ni se cambian las
  interfaces `I_AlmacenamientoCliente` e `I_AlmacenamientoPago`.
- **`Cliente` del paquete por defecto no es el `Cliente` del dominio.** El
  primero lo usan los almacenamientos CSV/JSON; el segundo es el cliente
  registrado de la ampliación. Se mantienen separados para no romper la
  aplicación anterior.
- **No hay clase `LoteTarjetas`.** Un lote son varias `TarjetaFidelizacion`
  creadas sin titular; una clase que solo agrupara una lista no aportaría nada.

## 6. Identificadores generados por la base de datos

En esta fase los constructores reciben un `id` positivo y lo validan con
`Validaciones.enteroPositivo(...)`. Las demostraciones usan identificadores
explícitos (1, 2, 3...), suficientes para construir objetos relacionados sin
MySQL.

En la fase 2, cuando el `AUTO_INCREMENT` genere el identificador, la capa de
persistencia seguirá este orden dentro de la transacción:

1. Insertar la fila padre con `PreparedStatement` y `RETURN_GENERATED_KEYS`.
2. Leer la clave generada.
3. Construir el objeto de dominio con ese `id`.
4. Insertar los hijos con la clave del padre.

Se descartó usar `id = 0` como «todavía no guardado» porque
`Validaciones.enteroPositivo(...)` lo rechaza y porque dos objetos nuevos
tendrían el mismo identificador provisional. Insertar primero y construir
después evita ambos problemas y encaja con las transacciones que necesitan las
reglas pendientes.

## 7. Estados y transiciones

| Clase | Estados en Java y MySQL | Transiciones |
| --- | --- | --- |
| `Producto` | `ACTIVO`, `RETIRADO` | `retirar()` y `reactivar()`. No se borra. |
| `Venta` | `BORRADOR`, `PENDIENTE_PAGO`, `PAGADA` | `registrar()` exige líneas; `confirmarPago()` exige que los cobros sumen el total. |
| `Incidencia` | `ABIERTA`, `EN_CURSO`, `RESUELTA` | `asignarResponsable(...)` pasa a `EN_CURSO`; `resolver()` a `RESUELTA`; `liberarResponsable()` vuelve a `ABIERTA`. |

Los tres estados usan los mismos nombres en el `CHECK` de MySQL. Las
transiciones no se pueden imponer con un `CHECK` de una sola fila: las valida
Java y las repetirá la transacción JDBC.

## 8. Qué garantiza cada capa

- **MySQL** garantiza unicidad de códigos, existencia de las referencias (FK),
  valores permitidos, importes positivos, coherencia de fechas de una misma fila,
  coherencia de la modalidad del producto, estado de la tarjeta, estado de la
  incidencia con su responsable y el historial automático de precios.
- **Java** garantiza las reglas que necesitan varios objetos o varias filas:
  solapes de funciones, ciclos de supervisión, condición obligatoria, acuerdos
  obligatorios, fechas de inscripción, venta con líneas, suma de cobros,
  devoluciones que no superan la línea, responsable de la misma estación y
  cantidades según la modalidad.
- **La fase JDBC** deberá repetir las reglas de Java dentro de la transacción,
  porque entre la validación y el `INSERT` otra sesión podría cambiar los datos.
  El detalle está en `07_reglas_de_negocio.md` y
  `08_operaciones_jdbc_futuras.md`.

## 9. Consecuencias del diseño

- El modelo Java es más rico que una copia de columnas: las clases se relacionan
  y validan, no solo guardan getters y setters.
- Hay objetos que no se pueden construir sin un identificador; es una
  simplificación consciente de la fase 1 y está resuelta en el punto 6.
- Las reglas que cruzan tablas quedan documentadas y comprobadas en Java, pero
  no se presentan como garantizadas por MySQL. Así no se confunde lo que la base
  rechaza con lo que solo rechaza la aplicación.
