# Modelo relacional y diccionario de datos

Documento de la entrega de `GasolineraDesdeCero`. Describe el modelo relacional
sin diagrama entidad-relación, tal como pide el enunciado, y recoge el
diccionario de datos de las 23 tablas de `sql/01_esquema.sql`.

## 1. Criterios generales del modelo

- Todas las tablas son InnoDB y usan `utf8mb4`.
- La clave primaria es siempre `id INT NOT NULL AUTO_INCREMENT`: es la clave
  técnica y no se muestra al usuario.
- Los códigos de negocio (`codigo`, `referencia`, `numero`, etc.) son `UNIQUE`
  cuando identifican una fila de cara al usuario. Así el `id` puede cambiar de
  valor entre entornos y el código sigue siendo estable.
- Las claves foráneas usan `ON UPDATE RESTRICT ON DELETE RESTRICT`. No se borra
  un registro que tenga hijos: las bajas de negocio se hacen cambiando el estado
  (producto retirado, incidencia resuelta, venta pagada).
- Los importes y precios son `DECIMAL(12,2)`. Las cantidades son
  `DECIMAL(12,3)` para admitir gramos en los productos a granel.
- Las fechas sin hora son `DATE`; los instantes son `DATETIME`.
- Los valores cerrados (estados, modalidades, tipos y medios de pago) se guardan
  como `VARCHAR` con un `CHECK`. Es más legible que un `ENUM` de MySQL y coincide
  con los enumerados de Java.
- Los booleanos se guardan como `TINYINT(1)` (`0` o `1`).
- No se guardan columnas calculadas por trigger salvo `historial_precio`, que es
  precisamente el objetivo del trigger obligatorio.

## 2. Modelo relacional

### 2.1 Grupos de tablas

| Grupo | Tablas | Para qué sirve |
| --- | --- | --- |
| Estaciones | `estacion`, `configuracion_facturacion`, `surtidor` | Lugares de venta, su ficha de facturación y sus equipos. |
| Personal | `empleado`, `funcion`, `asignacion_funcion`, `condicion_cajero`, `condicion_expendedor`, `condicion_responsable_tienda`, `condicion_jefe_estacion` | Personas, catálogo de funciones, periodos y condiciones de cada tipo. |
| Clientes | `cliente`, `tarjeta_fidelizacion` | Clientes registrados y tarjetas, con titular opcional. |
| Tienda | `producto`, `historial_precio` | Catálogo con modalidad fija y evolución de precios. |
| Proveedores | `proveedor`, `acuerdo_suministro` | Proveedores y qué productos suministra cada uno. |
| Campañas | `campania`, `inscripcion_campania` | Promociones y clientes inscritos. |
| Ventas | `venta`, `linea_venta`, `cobro`, `devolucion` | Tickets, sus líneas, los cobros y las devoluciones. |
| Incidencias | `incidencia` | Averías y tareas de una estación con su responsable actual. |

### 2.2 Relaciones

- **Estación y ficha de facturación (1:1).** `configuracion_facturacion.estacion_id`
  es `UNIQUE`: una estación tiene como máximo una ficha y una ficha pertenece a
  una sola estación. La aplicación exige que exista; la FK no puede obligarlo
  porque la ficha se inserta después de la estación.
- **Estación y surtidores (1:N).** Un surtidor pertenece a una estación. El
  número visible es único dentro de la estación, no en toda la empresa.
- **Estación y empleados (1:N).** `empleado.estacion_id` guarda la adscripción
  actual. Cambiar de estación no reescribe las ventas anteriores, porque cada
  venta guarda su propia estación.
- **Empleado y supervisor (1:N, autorrelación).** `empleado.supervisor_id` es una
  FK a `empleado`. Es opcional y representa la supervisión actual, no un
  histórico. No se confunde con ser jefe de estación.
- **Empleado, función y periodo (N:M con atributos).** `asignacion_funcion`
  relaciona un empleado con una función y añade `desde` y `hasta`. Un empleado
  puede tener varias funciones a la vez y recuperar una función después.
- **Asignación y condición (1:0..1).** Cada asignación tiene como mucho una fila
  en la tabla de condiciones que corresponde a su tipo: `condicion_cajero`,
  `condicion_expendedor`, `condicion_responsable_tienda` o
  `condicion_jefe_estacion`. Las cuatro tienen `UNIQUE(asignacion_id)`.
- **Cliente y tarjeta (1:0..1).** `tarjeta_fidelizacion.cliente_id` es `UNIQUE`
  y admite `NULL`. Muchas tarjetas pueden estar sin titular, pero un cliente no
  puede tener dos.
- **Producto e historial (1:N).** Cada cambio real de `producto.precio_venta`
  genera una fila en `historial_precio` con el precio anterior y el nuevo.
- **Proveedor y producto (N:M).** `acuerdo_suministro` relaciona ambos y añade
  la referencia del proveedor, el precio de compra y el plazo. La pareja
  proveedor-producto es única.
- **Campaña y cliente (N:M).** `inscripcion_campania` relaciona ambos y guarda
  la fecha de inscripción. La pareja campaña-cliente es única.
- **Estación, empleado y cliente con venta (1:N).** Una venta pertenece a una
  estación y la registra un empleado. El cliente es opcional: `NULL` representa
  una venta anónima y no se inventa un cliente genérico.
- **Venta y líneas (1:N).** Cada línea guarda producto, número de orden, cantidad,
  precio unitario e importe cobrados. El número de orden es único dentro de la
  venta.
- **Venta y cobros (1:N).** Una venta puede tener varios cobros parciales. La
  suma de cobros se compara con `venta.importe_total` al confirmar el pago.
- **Línea y devoluciones (1:N).** Cada devolución apunta a una línea concreta.
  No hay cabecera de devolución: varias devoluciones parciales de la misma línea
  son filas independientes.
- **Estación, empleado e incidencia (1:N).** Una incidencia pertenece a una
  estación. El responsable es opcional al abrirla y pasa a ser obligatorio
  cuando está en curso o resuelta.

### 2.3 Claves foráneas

Todas aplican `ON UPDATE RESTRICT ON DELETE RESTRICT`.

| Restricción | Origen | Destino |
| --- | --- | --- |
| `fk_configuracion_facturacion_estacion` | `configuracion_facturacion.estacion_id` | `estacion.id` |
| `fk_surtidor_estacion` | `surtidor.estacion_id` | `estacion.id` |
| `fk_empleado_estacion` | `empleado.estacion_id` | `estacion.id` |
| `fk_empleado_supervisor` | `empleado.supervisor_id` | `empleado.id` |
| `fk_asignacion_funcion_empleado` | `asignacion_funcion.empleado_id` | `empleado.id` |
| `fk_asignacion_funcion_funcion` | `asignacion_funcion.funcion_id` | `funcion.id` |
| `fk_condicion_cajero_asignacion` | `condicion_cajero.asignacion_id` | `asignacion_funcion.id` |
| `fk_condicion_expendedor_asignacion` | `condicion_expendedor.asignacion_id` | `asignacion_funcion.id` |
| `fk_condicion_responsable_tienda_asignacion` | `condicion_responsable_tienda.asignacion_id` | `asignacion_funcion.id` |
| `fk_condicion_jefe_asignacion` | `condicion_jefe_estacion.asignacion_id` | `asignacion_funcion.id` |
| `fk_tarjeta_cliente` | `tarjeta_fidelizacion.cliente_id` | `cliente.id` |
| `fk_historial_precio_producto` | `historial_precio.producto_id` | `producto.id` |
| `fk_acuerdo_proveedor` | `acuerdo_suministro.proveedor_id` | `proveedor.id` |
| `fk_acuerdo_producto` | `acuerdo_suministro.producto_id` | `producto.id` |
| `fk_inscripcion_campania` | `inscripcion_campania.campania_id` | `campania.id` |
| `fk_inscripcion_cliente` | `inscripcion_campania.cliente_id` | `cliente.id` |
| `fk_venta_estacion` | `venta.estacion_id` | `estacion.id` |
| `fk_venta_empleado` | `venta.empleado_id` | `empleado.id` |
| `fk_venta_cliente` | `venta.cliente_id` | `cliente.id` |
| `fk_linea_venta_venta` | `linea_venta.venta_id` | `venta.id` |
| `fk_linea_venta_producto` | `linea_venta.producto_id` | `producto.id` |
| `fk_cobro_venta` | `cobro.venta_id` | `venta.id` |
| `fk_devolucion_linea` | `devolucion.linea_venta_id` | `linea_venta.id` |
| `fk_devolucion_empleado` | `devolucion.empleado_id` | `empleado.id` |
| `fk_incidencia_estacion` | `incidencia.estacion_id` | `estacion.id` |
| `fk_incidencia_responsable` | `incidencia.empleado_responsable_id` | `empleado.id` |

### 2.4 Restricciones de unicidad

| Restricción | Columnas | Motivo |
| --- | --- | --- |
| `uq_estacion_codigo` | `estacion.codigo` | Código único de estación. |
| `uq_configuracion_facturacion_codigo` | `configuracion_facturacion.codigo` | Código único de ficha. |
| `uq_configuracion_facturacion_estacion` | `configuracion_facturacion.estacion_id` | Una ficha por estación. |
| `uq_surtidor_codigo_equipo` | `surtidor.codigo_equipo` | Equipo único en la empresa. |
| `uq_surtidor_estacion_numero` | `surtidor.estacion_id`, `numero_visible` | Número visible único en la estación. |
| `uq_empleado_codigo` | `empleado.codigo` | Código único de empleado. |
| `uq_empleado_dni` | `empleado.dni` | DNI único. |
| `uq_funcion_codigo` | `funcion.codigo` | Código único de función. |
| `uq_funcion_nombre` | `funcion.nombre` | Nombre único de función. |
| `uq_condicion_cajero_asignacion` | `condicion_cajero.asignacion_id` | Una condición por periodo. |
| `uq_condicion_expendedor_asignacion` | `condicion_expendedor.asignacion_id` | Una condición por periodo. |
| `uq_condicion_responsable_tienda_asignacion` | `condicion_responsable_tienda.asignacion_id` | Una condición por periodo. |
| `uq_condicion_jefe_asignacion` | `condicion_jefe_estacion.asignacion_id` | Una condición por periodo. |
| `uq_cliente_codigo` | `cliente.codigo` | Código único de cliente. |
| `uq_tarjeta_numero` | `tarjeta_fidelizacion.numero` | Número único de tarjeta. |
| `uq_tarjeta_cliente` | `tarjeta_fidelizacion.cliente_id` | Una tarjeta por cliente; varios `NULL` permitidos. |
| `uq_producto_referencia` | `producto.referencia` | Referencia comercial única. |
| `uq_proveedor_codigo` | `proveedor.codigo` | Código único de proveedor. |
| `uq_proveedor_identificacion` | `proveedor.identificacion_fiscal` | Identificación fiscal única. |
| `uq_acuerdo_proveedor_producto` | `acuerdo_suministro.proveedor_id`, `producto_id` | Un acuerdo por pareja. |
| `uq_campania_codigo` | `campania.codigo` | Código único de campaña. |
| `uq_inscripcion_cliente_campania` | `inscripcion_campania.campania_id`, `cliente_id` | Una inscripción por pareja. |
| `uq_venta_referencia` | `venta.referencia_ticket` | Ticket único en la empresa. |
| `uq_linea_venta_orden` | `linea_venta.venta_id`, `numero_orden` | Orden único dentro de la venta. |
| `uq_incidencia_referencia` | `incidencia.referencia` | Referencia única de incidencia. |

## 3. Diccionario de datos

En las tablas siguientes, la columna «Nulo» indica si se admite `NULL` y
«Defecto» el valor que pone MySQL cuando no se indica otro.

### 3.1 `estacion`

Estaciones de servicio de la empresa.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `codigo` | `VARCHAR(20)` | No | — | Código interno único. |
| `nombre` | `VARCHAR(100)` | No | — | Nombre comercial. |
| `direccion` | `VARCHAR(200)` | No | — | Dirección postal. |
| `telefono` | `VARCHAR(20)` | No | — | Teléfono de contacto. |
| `fecha_apertura` | `DATE` | No | — | Fecha de puesta en servicio. |

Restricciones: `pk_estacion`, `uq_estacion_codigo`.

### 3.2 `configuracion_facturacion`

Ficha de emisión de tickets de una estación.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `codigo` | `VARCHAR(20)` | No | — | Código único de la ficha. |
| `estacion_id` | `INT` | No | — | Estación a la que pertenece. |
| `serie_tickets` | `VARCHAR(20)` | No | — | Serie usada al numerar tickets. |
| `siguiente_numero` | `INT` | No | `1` | Primer número que debe usarse. |
| `texto_pie` | `VARCHAR(255)` | No | — | Texto al pie del justificante. |

Restricciones: `pk_configuracion_facturacion`,
`uq_configuracion_facturacion_codigo`,
`uq_configuracion_facturacion_estacion`, `ck_configuracion_siguiente_numero`
(`siguiente_numero > 0`), `fk_configuracion_facturacion_estacion`.

### 3.3 `surtidor`

Equipos de suministro de una estación.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `estacion_id` | `INT` | No | — | Estación propietaria. |
| `codigo_equipo` | `VARCHAR(20)` | No | — | Código único del equipo. |
| `numero_visible` | `INT` | No | — | Número que ve el cliente en la estación. |
| `tipo_combustible` | `VARCHAR(20)` | No | — | `GASOLINA_95`, `GASOLINA_98` o `DIESEL`. |
| `estado_servicio` | `VARCHAR(20)` | No | `OPERATIVO` | `OPERATIVO`, `AVERIADO` o `MANTENIMIENTO`. |

Restricciones: `pk_surtidor`, `uq_surtidor_codigo_equipo`,
`uq_surtidor_estacion_numero`, `ck_surtidor_numero_visible`
(`numero_visible > 0`), `ck_surtidor_tipo_combustible`,
`ck_surtidor_estado_servicio`, `fk_surtidor_estacion`.

### 3.4 `empleado`

Personas que trabajan en las estaciones, con su adscripción y supervisor
actuales.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `codigo` | `VARCHAR(20)` | No | — | Número interno único. |
| `dni` | `VARCHAR(20)` | No | — | Documento de identidad único. |
| `nombre` | `VARCHAR(100)` | No | — | Nombre completo. |
| `telefono` | `VARCHAR(20)` | Sí | — | Teléfono de contacto. |
| `email` | `VARCHAR(150)` | Sí | — | Correo de contacto. |
| `fecha_incorporacion` | `DATE` | No | — | Fecha de alta en la empresa. |
| `estacion_id` | `INT` | No | — | Estación actual. |
| `supervisor_id` | `INT` | Sí | — | Empleado que le supervisa; `NULL` si no tiene. |

Restricciones: `pk_empleado`, `uq_empleado_codigo`, `uq_empleado_dni`,
`ck_empleado_contacto` (teléfono o email), `ck_empleado_no_se_supervisa`
(`supervisor_id` distinto del propio `id`), `fk_empleado_estacion`,
`fk_empleado_supervisor`.

### 3.5 `funcion`

Catálogo de funciones laborales.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `codigo` | `VARCHAR(20)` | No | — | Código único. |
| `nombre` | `VARCHAR(80)` | No | — | Nombre único de la función. |
| `descripcion` | `VARCHAR(255)` | Sí | — | Explicación de la función. |
| `tipo` | `VARCHAR(25)` | No | — | `CAJERO`, `EXPENDEDOR`, `RESPONSABLE_TIENDA` o `JEFE_ESTACION`. |

Restricciones: `pk_funcion`, `uq_funcion_codigo`, `uq_funcion_nombre`,
`ck_funcion_tipo`. El `tipo` decide qué tabla de condiciones corresponde.

### 3.6 `asignacion_funcion`

Periodos en los que un empleado desempeña una función.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `empleado_id` | `INT` | No | — | Empleado del periodo. |
| `funcion_id` | `INT` | No | — | Función desempeñada. |
| `desde` | `DATETIME` | No | — | Inicio del periodo. |
| `hasta` | `DATETIME` | Sí | — | Fin; `NULL` mientras sigue vigente. |

Restricciones: `pk_asignacion_funcion`, `ck_asignacion_funcion_fechas`
(`hasta IS NULL OR hasta > desde`), `fk_asignacion_funcion_empleado`,
`fk_asignacion_funcion_funcion`.

### 3.7 `condicion_cajero`

Condición de un periodo de cajero.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `asignacion_id` | `INT` | No | — | Periodo de cajero. |
| `limite_devoluciones` | `DECIMAL(12,2)` | No | — | Límite autorizado de devoluciones del periodo. |

Restricciones: `pk_condicion_cajero`, `uq_condicion_cajero_asignacion`,
`ck_condicion_cajero_limite` (`limite_devoluciones > 0`),
`fk_condicion_cajero_asignacion`.

Observación: en Java el límite se guarda como `BigDecimal`; el enunciado no
concreta si son euros o número de operaciones. Se mantiene el dato sin
interpretarlo y queda como decisión de negocio para la fase siguiente.

### 3.8 `condicion_expendedor`

Acreditación de un periodo de expendedor.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `asignacion_id` | `INT` | No | — | Periodo de expendedor. |
| `numero_acreditacion` | `VARCHAR(30)` | No | — | Número de acreditación. |
| `caducidad_acreditacion` | `DATE` | No | — | Fecha de caducidad. |

Restricciones: `pk_condicion_expendedor`,
`uq_condicion_expendedor_asignacion`, `fk_condicion_expendedor_asignacion`.

### 3.9 `condicion_responsable_tienda`

Presupuesto de un periodo de responsable de tienda.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `asignacion_id` | `INT` | No | — | Periodo de responsable. |
| `presupuesto_compras` | `DECIMAL(12,2)` | No | — | Presupuesto autorizado. |

Restricciones: `pk_condicion_responsable_tienda`,
`uq_condicion_responsable_tienda_asignacion`,
`ck_condicion_responsable_presupuesto` (`presupuesto_compras >= 0`),
`fk_condicion_responsable_tienda_asignacion`.

### 3.10 `condicion_jefe_estacion`

Nivel de autorización de un periodo de jefe de estación.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `asignacion_id` | `INT` | No | — | Periodo de jefe. |
| `nivel_autorizacion` | `INT` | No | — | Nivel para operaciones excepcionales. |

Restricciones: `pk_condicion_jefe_estacion`, `uq_condicion_jefe_asignacion`,
`ck_condicion_jefe_nivel` (`nivel_autorizacion > 0`),
`fk_condicion_jefe_asignacion`.

### 3.11 `cliente`

Clientes registrados. Las compras anónimas no crean fila aquí.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `codigo` | `VARCHAR(20)` | No | — | Referencia de negocio única. |
| `nombre` | `VARCHAR(100)` | No | — | Nombre del cliente. |
| `telefono` | `VARCHAR(20)` | Sí | — | Teléfono de contacto. |
| `email` | `VARCHAR(150)` | Sí | — | Correo de contacto. |
| `matricula` | `VARCHAR(20)` | Sí | — | Matrícula opcional heredada de CSV/JSON. |

Restricciones: `pk_cliente`, `uq_cliente_codigo`, `ck_cliente_contacto`
(teléfono o email).

### 3.12 `tarjeta_fidelizacion`

Tarjetas emitidas, con titular opcional.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `numero` | `VARCHAR(30)` | No | — | Número impreso único. |
| `fecha_emision` | `DATE` | No | — | Fecha de registro del lote. |
| `cliente_id` | `INT` | Sí | — | Titular; `NULL` si no se ha entregado. |
| `fecha_asignacion` | `DATE` | Sí | — | Fecha de entrega; `NULL` si no tiene titular. |

Restricciones: `pk_tarjeta_fidelizacion`, `uq_tarjeta_numero`,
`uq_tarjeta_cliente`, `ck_tarjeta_estado` (si no hay titular no hay fecha de
asignación; si lo hay, la fecha existe y no es anterior a la emisión),
`fk_tarjeta_cliente`.

### 3.13 `producto`

Catálogo de productos de la tienda.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `referencia` | `VARCHAR(50)` | No | — | Referencia comercial única. |
| `descripcion` | `VARCHAR(200)` | No | — | Descripción del producto. |
| `precio_venta` | `DECIMAL(12,2)` | No | — | Precio vigente por unidad o kilogramo. |
| `estado` | `VARCHAR(20)` | No | `ACTIVO` | `ACTIVO` o `RETIRADO`. |
| `modalidad` | `VARCHAR(20)` | No | — | `ENVASADO` o `GRANEL`. |
| `formato_envase` | `VARCHAR(100)` | Sí | — | Solo en envasados. |
| `precision_pesada` | `INT` | Sí | — | Decimales admitidos; solo en granel, de 1 a 3. |

Restricciones: `pk_producto`, `uq_producto_referencia`, `ck_producto_precio`
(`precio_venta > 0`), `ck_producto_estado`, `ck_producto_modalidad`,
`ck_producto_detalle` (envasado con formato y sin precisión; granel al revés),
`ck_producto_precision` (entre 1 y 3 cuando existe).

### 3.14 `historial_precio`

Cambios de precio escritos automáticamente por el trigger.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `producto_id` | `INT` | No | — | Producto cuyo precio cambió. |
| `precio_anterior` | `DECIMAL(12,2)` | No | — | Precio antes del cambio. |
| `precio_nuevo` | `DECIMAL(12,2)` | No | — | Precio después del cambio. |
| `fecha_hora` | `DATETIME` | No | `CURRENT_TIMESTAMP` | Momento del cambio. |

Restricciones: `pk_historial_precio`, `ck_historial_precio_anterior` y
`ck_historial_precio_nuevo` (ambos mayores que cero),
`ck_historial_precio_cambio` (precio anterior distinto del nuevo),
`fk_historial_precio_producto`. La aplicación no inserta, edita ni borra estas
filas: las escribe el trigger.

### 3.15 `proveedor`

Proveedores del catálogo, siempre con al menos un acuerdo (regla de aplicación).

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `codigo` | `VARCHAR(20)` | No | — | Código interno único. |
| `identificacion_fiscal` | `VARCHAR(30)` | No | — | Identificación fiscal única. |
| `razon_social` | `VARCHAR(150)` | No | — | Nombre fiscal. |
| `telefono` | `VARCHAR(20)` | Sí | — | Teléfono de contacto. |
| `email` | `VARCHAR(150)` | Sí | — | Correo de contacto. |

Restricciones: `pk_proveedor`, `uq_proveedor_codigo`,
`uq_proveedor_identificacion`, `ck_proveedor_contacto` (teléfono o email).

### 3.16 `acuerdo_suministro`

Acuerdo vigente entre un proveedor y un producto.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `proveedor_id` | `INT` | No | — | Proveedor del acuerdo. |
| `producto_id` | `INT` | No | — | Producto suministrado. |
| `referencia_proveedor` | `VARCHAR(50)` | No | — | Referencia que usa el proveedor. |
| `precio_compra` | `DECIMAL(12,2)` | No | — | Precio de compra. |
| `plazo_entrega_dias` | `INT` | No | — | Plazo de entrega en días. |

Restricciones: `pk_acuerdo_suministro`, `uq_acuerdo_proveedor_producto`,
`ck_acuerdo_precio` (`precio_compra > 0`), `ck_acuerdo_plazo`
(`plazo_entrega_dias > 0`), `fk_acuerdo_proveedor`, `fk_acuerdo_producto`.

### 3.17 `campania`

Campañas promocionales.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `codigo` | `VARCHAR(30)` | No | — | Código único. |
| `nombre` | `VARCHAR(100)` | No | — | Nombre de la campaña. |
| `descripcion` | `VARCHAR(300)` | No | — | Descripción. |
| `fecha_inicio` | `DATE` | No | — | Primer día de la campaña. |
| `fecha_fin` | `DATE` | No | — | Último día de la campaña. |

Restricciones: `pk_campania`, `uq_campania_codigo`, `ck_campania_fechas`
(`fecha_fin >= fecha_inicio`).

### 3.18 `inscripcion_campania`

Inscripción de un cliente en una campaña.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `campania_id` | `INT` | No | — | Campaña. |
| `cliente_id` | `INT` | No | — | Cliente inscrito. |
| `fecha_inscripcion` | `DATE` | No | — | Fecha real de la inscripción. |

Restricciones: `pk_inscripcion_campania`, `uq_inscripcion_cliente_campania`,
`fk_inscripcion_campania`, `fk_inscripcion_cliente`. La fecha dentro del periodo
de la campaña no la puede comprobar un `CHECK`: es una regla pendiente.

### 3.19 `venta`

Tickets de la tienda.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `referencia_ticket` | `VARCHAR(50)` | No | — | Referencia única en la empresa. |
| `estacion_id` | `INT` | No | — | Estación donde se registró. |
| `empleado_id` | `INT` | No | — | Empleado que la registró. |
| `cliente_id` | `INT` | Sí | — | `NULL` en ventas anónimas. |
| `fecha_hora` | `DATETIME` | No | — | Momento de la venta. |
| `estado` | `VARCHAR(20)` | No | `BORRADOR` | `BORRADOR`, `PENDIENTE_PAGO` o `PAGADA`. |
| `importe_total` | `DECIMAL(12,2)` | No | `0.00` | Total copiado al registrar. |

Restricciones: `pk_venta`, `uq_venta_referencia`, `ck_venta_estado`,
`ck_venta_importe` (`importe_total >= 0`), `fk_venta_estacion`,
`fk_venta_empleado`, `fk_venta_cliente`.

### 3.20 `linea_venta`

Líneas de un ticket, con el precio realmente cobrado.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `venta_id` | `INT` | No | — | Venta a la que pertenece. |
| `producto_id` | `INT` | No | — | Producto vendido. |
| `numero_orden` | `INT` | No | — | Orden dentro de la venta. |
| `cantidad` | `DECIMAL(12,3)` | No | — | Unidades o kilogramos. |
| `precio_unitario` | `DECIMAL(12,2)` | No | — | Precio cobrado en el momento. |
| `importe` | `DECIMAL(12,2)` | No | — | Cantidad por precio, redondeado. |

Restricciones: `pk_linea_venta`, `uq_linea_venta_orden`,
`ck_linea_venta_cantidad` (`cantidad > 0`), `ck_linea_venta_precio`
(`precio_unitario > 0`), `ck_linea_venta_importe` (`importe > 0`),
`fk_linea_venta_venta`, `fk_linea_venta_producto`.

### 3.21 `cobro`

Cobros parciales o totales de una venta.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `venta_id` | `INT` | No | — | Venta cobrada. |
| `importe` | `DECIMAL(12,2)` | No | — | Importe del cobro. |
| `fecha_hora` | `DATETIME` | No | — | Momento del cobro. |
| `medio_pago` | `VARCHAR(20)` | No | — | `EFECTIVO`, `TARJETA` o `TRANSFERENCIA`. |

Restricciones: `pk_cobro`, `ck_cobro_importe` (`importe > 0`),
`ck_cobro_medio`, `fk_cobro_venta`.

### 3.22 `devolucion`

Devolución de una línea concreta.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `linea_venta_id` | `INT` | No | — | Línea devuelta. |
| `empleado_id` | `INT` | No | — | Empleado que la acepta. |
| `cantidad` | `DECIMAL(12,3)` | No | — | Cantidad devuelta. |
| `motivo` | `VARCHAR(200)` | No | — | Motivo de la devolución. |
| `fecha_hora` | `DATETIME` | No | — | Momento de la devolución. |
| `importe_reintegrado` | `DECIMAL(12,2)` | No | — | Dinero devuelto al cliente. |
| `apta_venta` | `TINYINT(1)` | No | `0` | Si el producto puede volver a venderse. |

Restricciones: `pk_devolucion`, `ck_devolucion_cantidad` (`cantidad > 0`),
`ck_devolucion_importe` (`importe_reintegrado >= 0`), `fk_devolucion_linea`,
`fk_devolucion_empleado`.

### 3.23 `incidencia`

Incidencias de trabajo de una estación.

| Columna | Tipo | Nulo | Defecto | Descripción |
| --- | --- | --- | --- | --- |
| `id` | `INT` | No | Auto | Clave primaria técnica. |
| `referencia` | `VARCHAR(50)` | No | — | Referencia única. |
| `estacion_id` | `INT` | No | — | Estación afectada. |
| `empleado_responsable_id` | `INT` | Sí | — | Responsable actual; `NULL` si está abierta. |
| `descripcion` | `VARCHAR(300)` | No | — | Descripción del problema. |
| `fecha_hora_apertura` | `DATETIME` | No | — | Momento de apertura. |
| `estado` | `VARCHAR(20)` | No | `ABIERTA` | `ABIERTA`, `EN_CURSO` o `RESUELTA`. |

Restricciones: `pk_incidencia`, `uq_incidencia_referencia`,
`ck_incidencia_estado`, `ck_incidencia_responsable` (abierta sin responsable;
en curso o resuelta con responsable), `fk_incidencia_estacion`,
`fk_incidencia_responsable`.

## 4. Reglas que el modelo no puede imponer solo con claves y CHECK

Están detalladas en `docs/07_reglas_de_negocio.md`. En resumen: alta conjunta
de estación y ficha, estación con al menos un surtidor, periodos de función sin
solape, ciclos de supervisión, condición obligatoria por asignación, acuerdos
obligatorios, fecha de inscripción dentro de la campaña, venta con al menos una
línea, suma de cobros igual al total, devoluciones que no superen la línea y
responsable de la incidencia en la misma estación.
