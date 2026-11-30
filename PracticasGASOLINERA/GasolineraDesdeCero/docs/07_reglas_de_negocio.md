# Reglas de negocio: garantizadas y pendientes

Documento del apartado 7 de la entrega. Distingue tres situaciones:

- **Garantizada por MySQL**: la base rechaza la operación con una restricción
  (`PRIMARY KEY`, `UNIQUE`, `FOREIGN KEY` o `CHECK`).
- **Pendiente**: MySQL no puede imponerla con una restricción sencilla. La
  valida Java en esta fase y deberá repetirse en la transacción JDBC de la fase
  2.
- **Decisión de negocio no implementada**: el dato existe, pero el enunciado no
  pide calcularlo ni comprobarlo todavía. Se deja constancia para no
  presentarlo como si estuviera resuelto.

La evidencia principal es `sql/04_comprobaciones.sql`. Los procedimientos que
provocan errores deliberados usan `CONTINUE HANDLER FOR SQLEXCEPTION`, así que
informan del `SQLSTATE` sin cortar el script. Los que demuestran una regla
pendiente terminan siempre con `ROLLBACK`: no dejan datos modificados.

> **Estado de ejecución.** En el equipo de preparación no había MySQL instalado.
> Las consultas y los procedimientos están revisados de forma estática y sus
> resultados esperados están comentados en el script, pero la ejecución real
> debe hacerse en el MySQL de clase. Hasta entonces, la evidencia es «preparada
> y revisada», no «ejecutada en local».

## 1. Reglas garantizadas por MySQL

| # | Regla | Mecanismo SQL | Evidencia preparada | Resultado esperado |
| --- | --- | --- | --- | --- |
| G1 | Los códigos de negocio no se repiten | `UNIQUE` en `estacion.codigo`, `empleado.codigo`, `empleado.dni`, `cliente.codigo`, `producto.referencia`, `proveedor.codigo`, `proveedor.identificacion_fiscal`, `campania.codigo`, `venta.referencia_ticket`, `incidencia.referencia`, `tarjeta.numero`, etc. | `probar_codigo_estacion_duplicado`, `probar_referencia_producto_duplicada`, `probar_numero_tarjeta_duplicado` | Los tres rechazan con `SQLSTATE 23000`. |
| G2 | Una estación tiene como máximo una ficha de facturación | `uq_configuracion_facturacion_estacion` | Consulta 1 de `04` | 5 estaciones y 5 fichas, una por estación. |
| G3 | El número visible de un surtidor no se repite dentro de su estación | `uq_surtidor_estacion_numero` | `probar_surtidor_numero_duplicado` | Rechazo con `SQLSTATE 23000`. |
| G4 | Un cliente no tiene dos tarjetas | `uq_tarjeta_cliente` | Datos de `03`: TAR-001, TAR-002 y TAR-004 asignadas a clientes distintos | No se puede insertar otra tarjeta para el mismo cliente. |
| G5 | Una pareja proveedor-producto solo tiene un acuerdo | `uq_acuerdo_proveedor_producto` | `probar_acuerdo_duplicado` | Rechazo con `SQLSTATE 23000`. |
| G6 | Un cliente no se inscribe dos veces en la misma campaña | `uq_inscripcion_cliente_campania` | `probar_inscripcion_duplicada` | Rechazo con `SQLSTATE 23000`. |
| G7 | El número de orden no se repite dentro de una venta | `uq_linea_venta_orden` | `probar_orden_linea_duplicado` | Rechazo con `SQLSTATE 23000`. |
| G8 | No se puede referenciar una fila que no existe | 26 claves foráneas con `RESTRICT` | `probar_estacion_inexistente` | Rechazo por FK con `SQLSTATE 23000`. |
| G9 | No se borra un padre que tiene hijos | `ON DELETE RESTRICT` en todas las FK | Consultas de `04` y datos de `03` | Un `DELETE` de una estación con surtidores, ventas o empleados falla. |
| G10 | Los estados y tipos solo toman valores permitidos | `ck_surtidor_tipo_combustible`, `ck_surtidor_estado_servicio`, `ck_funcion_tipo`, `ck_producto_estado`, `ck_producto_modalidad`, `ck_venta_estado`, `ck_cobro_medio`, `ck_incidencia_estado` | Datos de `03`; el esquema rechaza cualquier otro valor | Solo se aceptan los valores enumerados en el `CHECK`. |
| G11 | Los importes, precios, cantidades y plazos son positivos | `ck_producto_precio`, `ck_linea_venta_cantidad`, `ck_linea_venta_precio`, `ck_linea_venta_importe`, `ck_cobro_importe`, `ck_devolucion_cantidad`, `ck_acuerdo_precio`, `ck_acuerdo_plazo`, etc. | `probar_precio_cero` | Rechazo con `SQLSTATE 3819` (violación de `CHECK`). |
| G12 | Las fechas de una misma fila son coherentes | `ck_asignacion_funcion_fechas`, `ck_campania_fechas`, `ck_tarjeta_estado` | Datos de `03`; no hay una prueba específica porque el `CHECK` es de fila | Se rechaza `hasta <= desde`, `fecha_fin < fecha_inicio` y una tarjeta con titular sin fecha. |
| G13 | Un producto envasado no lleva precisión de pesada y uno a granel no lleva formato de envase | `ck_producto_detalle` y `ck_producto_precision` | Datos de `03`: 4 envasados y 2 graneles | Se rechaza una combinación contraria o una precisión fuera de 1-3. |
| G14 | Empleado, cliente y proveedor tienen al menos un medio de contacto | `ck_empleado_contacto`, `ck_cliente_contacto`, `ck_proveedor_contacto` | `probar_empleado_sin_contacto` | Rechazo con `SQLSTATE 3819`. |
| G15 | Un empleado no se supervisa a sí mismo | `ck_empleado_no_se_supervisa` | `probar_autosupervision` | Rechazo con `SQLSTATE 3819`. |
| G16 | Una incidencia abierta no tiene responsable y una en curso o resuelta sí lo tiene | `ck_incidencia_responsable` | `probar_incidencia_sin_responsable` | Rechazo con `SQLSTATE 3819`. |
| G17 | Un cambio real de precio genera una entrada histórica; el mismo precio, un cambio de descripción o un alta no la generan | Trigger `trg_producto_precio_historial` de `02_triggers.sql` | Pruebas 20 a 25 de `04` | Una entrada al cambiar 3,50 a 3,80; ninguna en los otros casos. |
| G18 | El `ROLLBACK` revierte a la vez el precio y su entrada histórica | Trigger `AFTER UPDATE` dentro de la misma transacción InnoDB | Prueba 24 de `04` | Tras el `ROLLBACK`, el precio vuelve a 3,75 y el historial a 1 fila. |
| G19 | El historial solo guarda cambios con precios positivos y distintos | `ck_historial_precio_anterior`, `ck_historial_precio_nuevo`, `ck_historial_precio_cambio` | El propio trigger solo inserta si `NEW.precio_venta <> OLD.precio_venta`; el `CHECK` es la última barrera | Una entrada 3,75 -> 3,75 sería rechazada. |

## 2. Reglas pendientes de MySQL

| # | Regla | Quién la valida ahora | Tratamiento propuesto en la fase JDBC | Evidencia preparada |
| --- | --- | --- | --- | --- |
| P1 | Estación y ficha de facturación se crean juntas; no queda una estación sin ficha | `Estacion.configurarFacturacion(...)` | Insertar estación, obtener la clave y insertar su ficha en la misma transacción; si falla la ficha, `ROLLBACK` de la estación | No se simula con referencias circulares; se explica en el punto 5 de `04`. |
| P2 | Toda estación debe tener al menos un surtidor y no se puede retirar el último | `Estacion.quitarSurtidor(...)` | Contar surtidores dentro de la transacción y bloquear la estación antes de borrar; el alta de estación incluye el primer surtidor | `probar_estacion_sin_surtidores_aceptada` (SQL acepta borrar EQ-006). |
| P3 | No se solapan dos periodos de la misma función para un empleado | `Empleado.asignarFuncion(...)` y `AsignacionFuncion.seSolapaCon(...)` | Consultar los periodos del mismo empleado y función con `SELECT ... FOR UPDATE` y rechazar el solape antes del `INSERT` | `probar_solape_funciones_aceptado` (SQL acepta dos periodos de cajero de EMP-001). |
| P4 | No hay ciclos de supervisión, ni directos ni indirectos | `Empleado.setSupervisor(...)` | Recorrer la cadena de supervisores dentro de la transacción, con bloqueo, antes de actualizar `supervisor_id` | `probar_ciclo_supervision_aceptado` (SQL acepta EMP-001 -> EMP-005 -> EMP-003 -> EMP-001). |
| P5 | Cada asignación tiene una condición de su tipo, y el tipo coincide con la función | `Empleado.asignarFuncion(...)` y `Funcion.admiteCondicion(...)` | Insertar asignación y condición en la misma transacción; si la condición no corresponde, no confirmar | `probar_condicion_ausente_aceptada` (SQL acepta un periodo de cajero sin fila en `condicion_cajero`). |
| P6 | Todo proveedor y todo producto tienen al menos un acuerdo, y no se borra el último | `Proveedor.estaCompleto()`, `AcuerdoSuministro.eliminar()` | Insertar proveedor, producto y acuerdo en una transacción; para el borrado, contar acuerdos con bloqueo antes del `DELETE` | `probar_proveedor_sin_acuerdo_aceptado` y `probar_producto_sin_acuerdo_aceptado` (SQL los acepta). |
| P7 | La fecha de inscripción está entre el inicio y el fin de la campaña | `InscripcionCampania` | Leer las fechas de la campaña con bloqueo y compararlas antes del `INSERT` | `probar_inscripcion_fuera_fechas_aceptada` (SQL acepta 2026-12-15 en una campaña que acaba el 2026-05-31). |
| P8 | Una venta registrada tiene al menos una línea | `Venta.registrar()` | Insertar la venta y sus líneas en una transacción; si la lista está vacía, no confirmar; comprobar el total | `probar_venta_sin_lineas_aceptada` (SQL acepta una venta sin líneas). |
| P9 | `venta.importe_total` coincide con la suma de `linea_venta.importe` | `Venta.registrar()` y `Venta.calcularImporteLineas()` | Calcular el total en Java, insertarlo en la venta y comprobar con un `SELECT SUM(...)` antes del `COMMIT` | Consulta 11 de `04`: en los datos de ejemplo coinciden las 10 líneas. |
| P10 | Al confirmar el pago, la suma de cobros coincide con el total y la venta no está ya pagada | `Venta.registrarCobro()` y `Venta.confirmarPago()` | Bloquear la venta con `FOR UPDATE`, comprobar el estado, insertar los cobros, sumarlos y cambiar a `PAGADA` solo si coinciden | `probar_cobros_no_cuadran_aceptado` (SQL acepta 6,00 cobrados de 10,35 y estado `PAGADA`). |
| P11 | La cantidad total devuelta no supera la comprada y el reintegro no supera el importe pendiente | `LineaVenta.puedeDevolver(...)` y `LineaVenta.calcularReintegro(...)` | Bloquear la línea y la venta, sumar devoluciones anteriores, validar cantidad y tope, calcular el reintegro proporcional e insertar | `probar_devolucion_excesiva_aceptada` (SQL acepta 1,000 kg de una línea de 1,250 kg ya devuelta). |
| P12 | La cantidad respeta la modalidad: entera en envasados, decimales de `precision_pesada` en granel | `Producto.validarCantidad(...)` | Consultar modalidad y precisión del producto dentro de la transacción y repetir la validación antes de insertar la línea o la devolución | `probar_cantidad_envasado_decimal_aceptada` (SQL acepta 0,500 de un envasado). |
| P13 | `linea_venta.importe` es la cantidad por el precio unitario, con redondeo a dos decimales | `LineaVenta` calcula el importe en el constructor | Calcular en Java con `Validaciones.redondearImporte(...)`, insertar el mismo valor y comprobar la coherencia antes del `COMMIT` | Consulta 11 de `04` (las 10 líneas cumplen `importe = cantidad × precio`). No hay `CHECK` porque comparar decimales con redondeo puede dar falsos rechazos. |
| P14 | El responsable de una incidencia trabaja en la estación de la incidencia | `Incidencia.asignarResponsable(...)` | Leer la estación del empleado y la de la incidencia con bloqueo y compararlas antes de actualizar el responsable | `probar_incidencia_otra_estacion_aceptada` (SQL acepta un responsable de EST-002 en una incidencia de EST-001). |
| P15 | Solo se devuelve de una venta pagada | `Devolucion` comprueba `linea.getVenta().getEstado() == PAGADA` | Leer el estado de la venta con `FOR UPDATE` y rechazar si no es `PAGADA` | No hay procedimiento específico; se comprueba en `DemostracionDevoluciones` y se repite en la operación JDBC de devolución. |
| P16 | La línea original no se modifica al devolver | `Devolucion` y `LineaVenta` no tocan cantidad, precio ni importe de la línea | Insertar solo en `devolucion`; no actualizar `linea_venta` | Consulta 18 de `04`: la línea conserva 1,250 kg y 8,99 € después de tres devoluciones. |

## 3. Decisiones de negocio no implementadas

| # | Regla o dato | Situación | Propuesta |
| --- | --- | --- | --- |
| D1 | `condicion_cajero.limite_devoluciones` | Se guarda como `DECIMAL(12,2)`, pero el enunciado no aclara si es un importe en euros o un número de operaciones. No se comprueba al devolver. | Decidir el significado y, si se usa, comprobar el acumulado del periodo antes de aceptar la devolución. |
| D2 | `condicion_expendedor.caducidad_acreditacion` | Se guarda y se muestra, pero no se impide trabajar con una acreditación caducada. | Comprobar la fecha al asignar una función de expendedor o al registrar una operación que la requiera. |
| D3 | Inmutabilidad de `historial_precio` | La aplicación no ofrece setters ni borrado (`CambioPrecio` es de solo lectura), pero MySQL permitiría un `UPDATE` o `DELETE` manual. | No añadir un trigger que bloquee el mantenimiento manual salvo que se pida; la aplicación ya no ofrece esas operaciones. |
| D4 | Histórico de supervisores, de titulares de tarjeta y de responsables de incidencia | El enunciado no los pide; solo se guarda la situación actual. | Si se necesitara trazabilidad, añadir tablas de periodos análogas a `asignacion_funcion`. |

## 4. Evidencias por escenario del enunciado

Esta matriz relaciona cada situación pedida con los datos de `03_datos.sql` y la
consulta o prueba de `04_comprobaciones.sql` que la demuestra.

| Escenario del enunciado | Datos de ejemplo | Comprobación |
| --- | --- | --- |
| Varias estaciones, cada una con configuración y surtidores, una con varios equipos | EST-001 a EST-005; EST-001 con EQ-001, EQ-002 y EQ-003 | Consultas 1 y 2 |
| Clientes con y sin tarjeta; tarjetas sin asignar | CLI-001 a CLI-006; TAR-003 y TAR-005 sin titular | Consultas 3 y 4 |
| Personal sin supervisor, con supervisor y alguien que supervisa a varios | EMP-001 supervisa a EMP-002 y EMP-003; EMP-004 y EMP-006 sin supervisor | Consulta 5 |
| Empleado con varias funciones, otro sin funciones y una función recuperada | EMP-001 con cajero y expendedor; EMP-006 sin funciones; EMP-002 recupera jefatura en 2026 | Consultas 6, 7 y 8 |
| Productos de las dos modalidades y cálculo entero frente a decimal | FR-500, FR-1000, AG-1500 (envasados); FR-GRANEL y CH-GRANEL (granel) | Consultas 10 y 11; líneas de TICK-0001 |
| Proveedor con varios productos y producto con varios proveedores, sin aislados | PROV-N con 3 productos; FR-500 con PROV-N, PROV-S y PROV-E | Consulta 12 (0 aislados) |
| Campaña sin inscritos, cliente sin campañas y participaciones múltiples | CAMP-SIN sin inscritos; CLI-006 sin campañas; CLI-001 en verano y Navidad | Consultas 13 y 14 |
| Incidencia sin asignar, empleado sin incidencias y responsable de varias | INC-001 sin asignar; EMP-002, EMP-004 y EMP-006 sin incidencias; EMP-003 responsable de INC-003 e INC-004 | Consultas 15 y 16 |
| Ventas anónimas e identificadas, tickets con varias líneas y venta con varios pagos | TICK-0002 y TICK-0004 anónimas; todas con 2 líneas; TICK-0001 con 10,00 + 5,99 | Consulta 17 |
| Devoluciones parciales sucesivas sin superar cantidad ni importe | 0,500 + 0,300 + 0,450 kg de la línea 2 de TICK-0001; 2 bolsas de la línea 1 | Consulta 18 |
| Cambio real de precio, mismo precio y cambio de descripción | 03 cambia FR-500 de 3,50 a 3,75; 04 prueba 3,75, descripción y alta | Pruebas 20 a 23 |
| Venta anterior con el precio intacto | TICK-0001 y TICK-0003 conservan 3,50; TICK-0004 cobra 3,75 | Consulta 19 |
| Cambio de precio dentro de una transacción que se deshace | 04 cambia a 3,80 y hace `ROLLBACK` | Prueba 24 |
| Referencias de negocio duplicadas | Estación, producto y tarjeta repetidos | Procedimientos de la sección 3 de `04` |
| Asociaciones repetidas | Acuerdo, inscripción y número de orden repetidos | Procedimientos de la sección 3 de `04` |
| Referencias a registros inexistentes | Venta con `estacion_id = 999999` | `probar_estacion_inexistente` |
| Reglas que quedan pendientes | Solape, ciclo, devolución excesiva, otra estación, fechas, cobros, venta vacía, condición ausente, acuerdos, surtidores y cantidad decimal | Procedimientos de la sección 4 de `04`, todos con `ROLLBACK` |

## 5. Comprobaciones estáticas realizadas

- Las columnas usadas en `03` y `04` existen en `01_esquema.sql`.
- Ningún `INSERT` omite una columna `NOT NULL` sin valor por defecto.
- Los 24 procedimientos de `04` tienen su `CREATE`, su `CALL` y su `DROP`.
- Los bloques `BEGIN/END`, los `DELIMITER` y las transacciones están
  equilibrados: 24 procedimientos, 24 manejadores, 26 `START TRANSACTION` y 26
  `ROLLBACK`.
- Las 23 tablas del esquema tienen datos, salvo `historial_precio`, que se llena
  con el trigger.
- Java compila 60 clases con Java 21 y las nueve demostraciones terminan sin
  errores.

## 6. Tratamiento general en la fase JDBC

1. Abrir una conexión con `autoCommit = false`.
2. Validar primero en Java con los mismos métodos del dominio.
3. Volver a comprobar dentro de la transacción las reglas que dependen de otras
   filas, usando `SELECT ... FOR UPDATE` cuando haya riesgo de concurrencia.
4. Insertar o actualizar con `PreparedStatement`, en el orden que respete las
   claves foráneas.
5. Hacer `COMMIT` solo si todas las comprobaciones pasan; ante cualquier error,
   `ROLLBACK`.
6. Traducir los errores de MySQL a mensajes de negocio: `SQLSTATE 23000` para
   duplicados o FK, `3819` para `CHECK`, y los mensajes propios de Java para las
   reglas pendientes.

Las tres operaciones concretas se describen en
`08_operaciones_jdbc_futuras.md`.
