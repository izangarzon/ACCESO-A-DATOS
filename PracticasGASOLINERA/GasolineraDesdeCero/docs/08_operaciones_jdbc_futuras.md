# Tres operaciones futuras mediante JDBC

Documento del apartado 8 de la entrega. Describe tres operaciones que se
implementarán en la fase 2 con JDBC, sus datos de entrada, las reglas que deben
respetar y el esquema de la transacción. **No se implementan todavía**: el
enunciado pide describirlas, no adelantar la persistencia.

## 1. Criterios comunes

- La conexión se obtendrá de `gasolinera.persistencia.ConexionMySQL` (clase
  futura) con las variables de entorno `GASOLINERA_MYSQL_URL`,
  `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`. No se escriben
  credenciales en el código.
- Cada operación abre una conexión, pone `autoCommit = false` y usa
  `PreparedStatement`. Si todo va bien, `commit()`; si algo falla, `rollback()`.
- Las reglas se comprueban primero en Java con los métodos del dominio y
  después otra vez en SQL, porque entre una comprobación y un `INSERT` otra
  sesión podría modificar los datos.
- Los identificadores generados se leen con
  `Statement.RETURN_GENERATED_KEYS` y se usan para las filas hijas.
- Los errores de MySQL se traducen a mensajes de negocio:
  - `SQLSTATE 23000`: código duplicado, asociación repetida o FK inexistente.
  - `SQLSTATE 3819`: violación de un `CHECK`.
  - Errores propios (`IllegalArgumentException`, `IllegalStateException`): se
    lanzan antes de llegar a SQL y se muestran al usuario.

## 2. Operación 1: registrar una venta con sus líneas y cobros

### 2.1 Para qué sirve

Cierra un ticket de tienda: crea la venta, sus líneas con el precio cobrado y,
si el cliente paga en ese momento, uno o varios cobros. La venta queda
`PENDIENTE_PAGO` si no se cobra todo y `PAGADA` si la suma coincide.

### 2.2 Datos de entrada

| Dato | Tipo Java | Obligatorio | Regla |
| --- | --- | --- | --- |
| `referenciaTicket` | `String` | Sí | Única. Puede venir de la ficha de facturación o proponerse desde fuera. |
| `estacionCodigo` | `String` | Sí | Debe existir. |
| `empleadoCodigo` | `String` | Sí | Debe existir. |
| `clienteCodigo` | `String` | No | `null` = venta anónima; si viene, debe existir. |
| `fechaHora` | `LocalDateTime` | Sí | No puede ser `null`. |
| `lineas` | `List<LineaEntrada>` | Sí | Al menos una. |
| `linea.productoReferencia` | `String` | Sí | Debe existir. |
| `linea.cantidad` | `BigDecimal` | Sí | Positiva y válida según la modalidad. |
| `linea.numeroOrden` | `int` | Sí | Positivo y único dentro de la venta. |
| `cobros` | `List<CobroEntrada>` | No | Si falta, la venta queda pendiente. |
| `cobro.importe` | `BigDecimal` | Sí | Positivo. |
| `cobro.fechaHora` | `LocalDateTime` | Sí | No puede ser `null`. |
| `cobro.medioPago` | `MedioPago` | Sí | `EFECTIVO`, `TARJETA` o `TRANSFERENCIA`. |

### 2.3 Reglas que debe respetar

1. La referencia de ticket no puede repetirse (`uq_venta_referencia`).
2. La estación, el empleado y, si existe, el cliente deben existir (FK).
3. La venta debe tener al menos una línea (`Venta.registrar()`).
4. Cada producto debe existir. El precio unitario se lee de
   `producto.precio_venta` en el momento de la venta y se guarda en la línea:
   los cambios posteriores del catálogo no reescriben el ticket.
5. La cantidad se valida con `Producto.validarCantidad(...)`: entera en
   envasados, con los decimales de `precision_pesada` en granel.
6. El número de orden es único dentro de la venta
   (`uq_linea_venta_orden`).
7. `linea_venta.importe` se calcula con
   `Validaciones.redondearImporte(cantidad × precioUnitario)`.
8. `venta.importe_total` es la suma de los importes de las líneas.
9. La suma de los cobros no puede superar el total. Si es menor, la venta queda
   `PENDIENTE_PAGO`; si coincide, pasa a `PAGADA`
   (`Venta.confirmarPago()`).
10. Una venta `PAGADA` no admite más cobros.
11. Si se reserva el número de ticket con la ficha de facturación, hay que
    bloquear la ficha, leer `siguiente_numero`, usarlo y actualizarlo en la
    misma transacción.

### 2.4 Esquema de la transacción

```text
START TRANSACTION;

-- 1. Leer estación, empleado y cliente por su código.
SELECT id FROM estacion WHERE codigo = ?;
SELECT id FROM empleado WHERE codigo = ?;
SELECT id FROM cliente  WHERE codigo = ?;          -- solo si no es anónima

-- 2. Para cada línea, leer el producto y su modalidad.
SELECT id, precio_venta, modalidad, precision_pesada
FROM producto WHERE referencia = ?;

-- 3. Insertar la venta en borrador.
INSERT INTO venta
    (referencia_ticket, estacion_id, empleado_id, cliente_id,
     fecha_hora, estado, importe_total)
VALUES (?, ?, ?, ?, ?, 'BORRADOR', 0.00);

-- 4. Insertar las líneas con el id generado de la venta.
INSERT INTO linea_venta
    (venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe)
VALUES (?, ?, ?, ?, ?, ?);

-- 5. Cerrar la venta con el total calculado.
UPDATE venta
SET estado = 'PENDIENTE_PAGO', importe_total = ?
WHERE id = ?;

-- 6. Insertar los cobros, si los hay.
INSERT INTO cobro (venta_id, importe, fecha_hora, medio_pago)
VALUES (?, ?, ?, ?);

-- 7. Comprobar la suma antes de marcar como pagada.
SELECT COALESCE(SUM(importe), 0) FROM cobro WHERE venta_id = ?;

-- 8. Solo si la suma coincide con el total.
UPDATE venta SET estado = 'PAGADA' WHERE id = ?;

COMMIT;
```

Si la lista de líneas está vacía, si la suma de cobros supera el total o si
cualquier producto no existe, se hace `ROLLBACK` y no queda ni la venta ni sus
hijos.

### 2.5 Resultado

Se devuelve el `id` de la venta, la referencia, el total, el total cobrado y el
estado final (`PENDIENTE_PAGO` o `PAGADA`).

## 3. Operación 2: registrar una devolución parcial

### 3.1 Para qué sirve

Acepta la devolución de una cantidad de una línea concreta de una venta ya
pagada, calcula el reintegro con el precio cobrado en su día y deja la línea
original intacta.

### 3.2 Datos de entrada

| Dato | Tipo Java | Obligatorio | Regla |
| --- | --- | --- | --- |
| `referenciaTicket` | `String` | Sí | La venta debe existir y estar `PAGADA`. |
| `numeroOrden` | `int` | Sí | La línea debe pertenecer a esa venta. |
| `empleadoCodigo` | `String` | Sí | Debe existir. |
| `cantidad` | `BigDecimal` | Sí | Positiva, válida según la modalidad y no superior a lo que queda por devolver. |
| `motivo` | `String` | Sí | No puede estar vacío. |
| `fechaHora` | `LocalDateTime` | Sí | No puede ser `null`. |
| `aptaParaVenta` | `boolean` | Sí | Se guarda en `apta_venta`. |

### 3.3 Reglas que debe respetar

1. La venta debe estar `PAGADA`; una venta pendiente no admite devoluciones.
2. La línea debe pertenecer a esa venta.
3. La cantidad debe ser positiva y respetar la modalidad del producto.
4. La suma de las devoluciones anteriores más la nueva no puede superar la
   cantidad comprada (`LineaVenta.puedeDevolver(...)`).
5. El reintegro es `cantidad × precio_unitario` de la línea, redondeado a dos
   decimales, pero nunca superior al importe que queda por reintegrar
   (`LineaVenta.calcularReintegro(...)`).
6. No se modifica `linea_venta`: solo se inserta en `devolucion`.
7. Las devoluciones simultáneas de la misma línea deben serializarse con
   `SELECT ... FOR UPDATE` para que dos sesiones no sumen de más.

### 3.4 Esquema de la transacción

```text
START TRANSACTION;

-- 1. Bloquear la venta y la línea, y leer sus datos.
SELECT v.id, v.estado, lv.id AS linea_id, lv.cantidad, lv.precio_unitario,
       lv.importe, p.modalidad, p.precision_pesada
FROM venta v
JOIN linea_venta lv ON lv.venta_id = v.id
JOIN producto p ON p.id = lv.producto_id
WHERE v.referencia_ticket = ? AND lv.numero_orden = ?
FOR UPDATE;

-- 2. Sumar lo ya devuelto de esa línea.
SELECT COALESCE(SUM(cantidad), 0), COALESCE(SUM(importe_reintegrado), 0)
FROM devolucion
WHERE linea_venta_id = ?;

-- 3. Comprobar estado, modalidad, cantidad y tope; calcular el reintegro.

-- 4. Insertar la devolución.
INSERT INTO devolucion
    (linea_venta_id, empleado_id, cantidad, motivo, fecha_hora,
     importe_reintegrado, apta_venta)
VALUES (?, ?, ?, ?, ?, ?, ?);

COMMIT;
```

Si la venta no está pagada, si la cantidad supera lo pendiente o si el
reintegro calculado no cabe en el importe restante, se hace `ROLLBACK`.

### 3.5 Resultado

Se devuelve el `id` de la devolución, el importe reintegrado, la cantidad total
devuelta de la línea y el importe que aún se podría devolver.

## 4. Operación 3: dar de alta una estación completa

### 4.1 Para qué sirve

Crea en una sola transacción la estación, su ficha de facturación y su primer
surtidor. Evita dejar una estación sin ficha o sin equipos, que son reglas que
MySQL no puede imponer con una FK.

### 4.2 Datos de entrada

| Dato | Tipo Java | Obligatorio | Regla |
| --- | --- | --- | --- |
| `estacion.codigo` | `String` | Sí | Único. |
| `estacion.nombre` | `String` | Sí | No vacío. |
| `estacion.direccion` | `String` | Sí | No vacía. |
| `estacion.telefono` | `String` | Sí | No vacío. |
| `estacion.fechaApertura` | `LocalDate` | Sí | No puede ser `null`. |
| `configuracion.codigo` | `String` | Sí | Único. |
| `configuracion.serieTickets` | `String` | Sí | No vacía. |
| `configuracion.siguienteNumero` | `int` | Sí | Mayor que cero. |
| `configuracion.textoPie` | `String` | Sí | No vacío. |
| `surtidor.codigoEquipo` | `String` | Sí | Único en la empresa. |
| `surtidor.numeroVisible` | `int` | Sí | Positivo y único en la estación. |
| `surtidor.tipoCombustible` | `TipoCombustible` | Sí | Valor del enumerado. |
| `surtidor.estadoServicio` | `EstadoServicio` | Sí | Valor del enumerado. |

### 4.3 Reglas que debe respetar

1. `estacion.codigo`, `configuracion.codigo` y `surtidor.codigo_equipo` son
   únicos.
2. Una estación tiene exactamente una ficha de facturación
   (`uq_configuracion_facturacion_estacion`).
3. La estación debe tener al menos un surtidor; por eso el alta incluye el
   primero en la misma transacción.
4. `siguiente_numero` es mayor que cero.
5. El número visible es positivo y único dentro de la estación.
6. El tipo de combustible y el estado del surtidor pertenecen a sus
   enumerados.
7. Si falla cualquiera de los tres inserts, se deshacen los anteriores: no
   queda una estación huérfana.

### 4.4 Esquema de la transacción

```text
START TRANSACTION;

INSERT INTO estacion
    (codigo, nombre, direccion, telefono, fecha_apertura)
VALUES (?, ?, ?, ?, ?);
-- Leer el id generado de la estación.

INSERT INTO configuracion_facturacion
    (codigo, estacion_id, serie_tickets, siguiente_numero, texto_pie)
VALUES (?, ?, ?, ?, ?);

INSERT INTO surtidor
    (estacion_id, codigo_equipo, numero_visible, tipo_combustible, estado_servicio)
VALUES (?, ?, ?, ?, ?);

COMMIT;
```

### 4.5 Resultado

Se devuelven los `id` de la estación, la ficha y el surtidor. Si el alta se
repite, la primera inserción ya falla por el código único y no se llega a las
demás.

## 5. Pruebas previstas para la fase 2

Cada operación se probará contra una base de pruebas con estos casos:

| Operación | Caso correcto | Casos que deben fallar |
| --- | --- | --- |
| Venta | Venta con dos líneas y dos cobros que suman el total | Sin líneas, producto inexistente, cantidad 1,5 en envasado, orden repetido, cobros que superan el total |
| Devolución | Devolución parcial de una línea pagada | Venta pendiente, cantidad superior a la comprada, segunda devolución que supera el total, cantidad con demasiados decimales |
| Alta de estación | Estación con ficha y primer surtidor | Código repetido, ficha repetida, número visible repetido, fallo al insertar el surtidor (debe deshacer la estación) |

Las pruebas deben comprobar también que, tras un fallo, no queda ninguna fila a
medias. Esa es la diferencia entre validar solo en Java y validar dentro de una
transacción.

## 6. Otras altas conjuntas previstas

El mismo patrón se aplicará a:

- **Proveedor + producto + acuerdo**: no se confirma hasta que ambos tienen al
  menos un acuerdo (regla P6).
- **Empleado + asignación + condición**: se insertan las tres filas juntas y se
  comprueba que la condición corresponde al tipo de función (regla P5).
- **Campaña + inscripción**: se comprueba la fecha dentro del periodo antes de
  insertar (regla P7).
- **Incidencia + responsable**: se comprueba que el empleado trabaja en la
  estación antes de asignarlo (regla P14).

No se incluyen aquí como operaciones completas para no repetir el mismo esquema
de transacción; quedan cubiertas por las reglas y por las pruebas de
`04_comprobaciones.sql`.
