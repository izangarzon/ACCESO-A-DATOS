-- Comprobaciones del esquema, de los datos de ejemplo y del trigger de precios.
-- Ejecutar después de 01_esquema.sql, 02_triggers.sql y 03_datos.sql.
--
-- Este archivo NO se ejecuta durante la preparación inicial: solo comprueba.
-- Los errores deliberados están dentro de procedimientos con un manejador
-- (CONTINUE HANDLER), así que se informan pero no interrumpen el resto.
-- Las pruebas que modifican datos abren una transacción y terminan con ROLLBACK.
-- Ejecutadlo entero en una misma sesión para conservar las variables @... que
-- se usan en las comprobaciones del trigger.
USE gasolinera_mysql;
SET NAMES utf8mb4;

-- ============================================================
-- 1. Consultas de diseño
-- ============================================================

-- 1. Estaciones, su ficha de facturación y número de surtidores.
SELECT
    e.codigo AS estacion,
    e.nombre,
    cf.serie_tickets,
    cf.siguiente_numero,
    COUNT(s.id) AS surtidores
FROM estacion e
JOIN configuracion_facturacion cf ON cf.estacion_id = e.id
LEFT JOIN surtidor s ON s.estacion_id = e.id
GROUP BY e.id, e.codigo, e.nombre, cf.serie_tickets, cf.siguiente_numero
ORDER BY e.codigo;
-- Esperado: 5 estaciones. EST-001 tiene 3 surtidores, EST-002 tiene 2 y el
-- resto 1. Cada estación tiene exactamente una ficha de facturación.

-- 2. Surtidores con su estación, incluidos los averiados.
SELECT
    e.codigo AS estacion,
    s.codigo_equipo,
    s.numero_visible,
    s.tipo_combustible,
    s.estado_servicio
FROM surtidor s
JOIN estacion e ON e.id = s.estacion_id
ORDER BY e.codigo, s.numero_visible;
-- Esperado: 8 surtidores. EQ-002 aparece AVERIADO y EQ-003 en MANTENIMIENTO,
-- pero siguen perteneciendo a su estación.

-- 3. Clientes con tarjeta y clientes sin tarjeta.
SELECT
    c.codigo AS cliente,
    c.nombre,
    COALESCE(t.numero, 'sin tarjeta') AS tarjeta
FROM cliente c
LEFT JOIN tarjeta_fidelizacion t ON t.cliente_id = c.id
ORDER BY c.codigo;
-- Esperado: CLI-001, CLI-002 y CLI-003 tienen tarjeta; CLI-004, CLI-005 y
-- CLI-006 aparecen como "sin tarjeta".

-- 4. Tarjetas registradas que todavía no tienen titular.
SELECT numero, fecha_emision
FROM tarjeta_fidelizacion
WHERE cliente_id IS NULL
ORDER BY numero;
-- Esperado: TAR-003 y TAR-005.

-- 5. Supervisión actual: quién no tiene supervisor y cuántos dependen de cada uno.
SELECT
    e.codigo AS empleado,
    e.nombre,
    COALESCE(s.codigo, 'sin supervisor') AS supervisor,
    (SELECT COUNT(*) FROM empleado x WHERE x.supervisor_id = e.id) AS supervisa_a
FROM empleado e
LEFT JOIN empleado s ON s.id = e.supervisor_id
ORDER BY e.codigo;
-- Esperado: EMP-001 supervisa a 2 (EMP-002 y EMP-003); EMP-003 supervisa a 1
-- (EMP-005); EMP-001, EMP-004 y EMP-006 no tienen supervisor.

-- 6. Funciones vigentes (periodos sin fecha de fin).
SELECT
    e.codigo AS empleado,
    e.nombre,
    f.codigo AS funcion,
    af.desde
FROM empleado e
JOIN asignacion_funcion af ON af.empleado_id = e.id
JOIN funcion f ON f.id = af.funcion_id
WHERE af.hasta IS NULL
ORDER BY e.codigo, f.codigo;
-- Esperado: EMP-001 tiene dos funciones simultáneas (FUN-CAJ y FUN-EXP).
-- EMP-002, EMP-003, EMP-004 y EMP-005 tienen una. EMP-006 no aparece.

-- 7. Empleados sin ninguna función asignada.
SELECT e.codigo, e.nombre
FROM empleado e
LEFT JOIN asignacion_funcion af ON af.empleado_id = e.id
WHERE af.id IS NULL;
-- Esperado: EMP-006.

-- 8. Empleado que recuperó una función después de un periodo finalizado.
SELECT
    e.codigo AS empleado,
    f.codigo AS funcion,
    af.desde,
    COALESCE(DATE_FORMAT(af.hasta, '%Y-%m-%d %H:%i:%s'), 'vigente') AS hasta
FROM asignacion_funcion af
JOIN empleado e ON e.id = af.empleado_id
JOIN funcion f ON f.id = af.funcion_id
WHERE e.codigo = 'EMP-002'
ORDER BY f.codigo, af.desde;
-- Esperado: EMP-002 fue jefe (2023-2024), responsable de tienda (2024-2025) y
-- volvió a ser jefe desde 2026. Los periodos de la misma función no se solapan.

-- 9. Cobertura de condiciones por tipo de función.
SELECT
    f.codigo AS funcion,
    COUNT(af.id) AS periodos,
    COUNT(cc.id) AS condiciones_cajero,
    COUNT(ce.id) AS condiciones_expendedor,
    COUNT(crt.id) AS condiciones_responsable,
    COUNT(cje.id) AS condiciones_jefe
FROM asignacion_funcion af
JOIN funcion f ON f.id = af.funcion_id
LEFT JOIN condicion_cajero cc ON cc.asignacion_id = af.id
LEFT JOIN condicion_expendedor ce ON ce.asignacion_id = af.id
LEFT JOIN condicion_responsable_tienda crt ON crt.asignacion_id = af.id
LEFT JOIN condicion_jefe_estacion cje ON cje.asignacion_id = af.id
GROUP BY f.codigo
ORDER BY f.codigo;
-- Esperado: cada función tiene 2 periodos y 2 condiciones del tipo que le
-- corresponde. Los datos están completos, pero esta regla NO la impone una FK:
-- queda pendiente para Java/JDBC (aviso 5 del final de 01_esquema.sql).

-- 10. Productos de las dos modalidades, incluido el retirado.
SELECT
    referencia,
    descripcion,
    modalidad,
    formato_envase,
    precision_pesada,
    precio_venta,
    estado
FROM producto
ORDER BY referencia;
-- Esperado: 6 productos. ENVASADO informa formato y deja precision_pesada NULL;
-- GRANEL hace lo contrario. FR-ANTIGUO está RETIRADO y no se borra.

-- 11. Coherencia entre cantidad, precio e importe de cada línea.
SELECT
    v.referencia_ticket,
    lv.numero_orden,
    p.referencia AS producto,
    lv.cantidad,
    lv.precio_unitario,
    lv.importe,
    ROUND(lv.cantidad * lv.precio_unitario, 2) AS importe_calculado
FROM linea_venta lv
JOIN venta v ON v.id = lv.venta_id
JOIN producto p ON p.id = lv.producto_id
ORDER BY v.referencia_ticket, lv.numero_orden;
-- Esperado: 10 líneas y, en todas, importe = importe_calculado. Hay cantidades
-- enteras (envasado) y decimales (granel).

-- 12. Proveedores y productos que se quedaron sin acuerdo.
SELECT 'proveedor sin acuerdo' AS caso, p.codigo AS referencia
FROM proveedor p
LEFT JOIN acuerdo_suministro a ON a.proveedor_id = p.id
WHERE a.id IS NULL
UNION ALL
SELECT 'producto sin acuerdo', pr.referencia
FROM producto pr
LEFT JOIN acuerdo_suministro a ON a.producto_id = pr.id
WHERE a.id IS NULL;
-- Esperado: 0 filas. Todos los proveedores y productos tienen al menos un
-- acuerdo. La regla no la puede imponer una FK: es un aviso del esquema.

-- 13. Campañas con y sin inscripciones.
SELECT
    c.codigo,
    c.nombre,
    COUNT(ic.id) AS inscritos
FROM campania c
LEFT JOIN inscripcion_campania ic ON ic.campania_id = c.id
GROUP BY c.id, c.codigo, c.nombre
ORDER BY c.codigo;
-- Esperado: 5 campañas. CAMP-SIN tiene 0 inscritos y el resto al menos uno.

-- 14. Clientes que no participan en ninguna campaña.
SELECT c.codigo, c.nombre
FROM cliente c
LEFT JOIN inscripcion_campania ic ON ic.cliente_id = c.id
WHERE ic.id IS NULL;
-- Esperado: CLI-006.

-- 15. Incidencias con su estación y responsable actual.
SELECT
    i.referencia,
    e.codigo AS estacion,
    COALESCE(emp.codigo, 'sin asignar') AS responsable,
    i.estado
FROM incidencia i
JOIN estacion e ON e.id = i.estacion_id
LEFT JOIN empleado emp ON emp.id = i.empleado_responsable_id
ORDER BY i.referencia;
-- Esperado: INC-001 sin asignar y en estado ABIERTA; EMP-003 es responsable de
-- INC-003 e INC-004; el resto tiene un responsable de su misma estación.

-- 16. Empleados sin ninguna incidencia asignada.
SELECT e.codigo, e.nombre
FROM empleado e
LEFT JOIN incidencia i ON i.empleado_responsable_id = e.id
WHERE i.id IS NULL
ORDER BY e.codigo;
-- Esperado: EMP-002, EMP-004 y EMP-006.

-- 17. Ventas anónimas e identificadas, con líneas y suma de cobros.
SELECT
    v.referencia_ticket,
    CASE WHEN v.cliente_id IS NULL THEN 'anónima' ELSE c.codigo END AS cliente,
    v.estado,
    v.importe_total,
    (SELECT COUNT(*) FROM linea_venta lv WHERE lv.venta_id = v.id) AS lineas,
    (SELECT COALESCE(SUM(cb.importe), 0) FROM cobro cb WHERE cb.venta_id = v.id) AS cobrado
FROM venta v
LEFT JOIN cliente c ON c.id = v.cliente_id
ORDER BY v.referencia_ticket;
-- Esperado: TICK-0002 y TICK-0004 son anónimas. Todas tienen 2 líneas.
-- TICK-0001 se pagó con dos cobros (10,00 + 5,99 = 15,99). TICK-0005 está
-- PENDIENTE_PAGO y solo tiene un cobro parcial de 5,00 frente a 10,35.

-- 18. Devoluciones sucesivas de una misma línea.
SELECT
    v.referencia_ticket,
    lv.numero_orden,
    p.referencia AS producto,
    lv.cantidad AS cantidad_comprada,
    lv.importe AS importe_compra,
    (SELECT SUM(d.cantidad) FROM devolucion d
      WHERE d.linea_venta_id = lv.id) AS cantidad_devuelta,
    (SELECT SUM(d.importe_reintegrado) FROM devolucion d
      WHERE d.linea_venta_id = lv.id) AS importe_reintegrado,
    COUNT(d.id) AS numero_devoluciones
FROM linea_venta lv
JOIN venta v ON v.id = lv.venta_id
JOIN producto p ON p.id = lv.producto_id
LEFT JOIN devolucion d ON d.linea_venta_id = lv.id
WHERE EXISTS (SELECT 1 FROM devolucion d2 WHERE d2.linea_venta_id = lv.id)
GROUP BY v.referencia_ticket, lv.numero_orden, p.referencia, lv.cantidad, lv.importe
ORDER BY v.referencia_ticket, lv.numero_orden;
-- Esperado: 2 líneas devueltas de TICK-0001. En cada una, la cantidad devuelta
-- coincide con la comprada y el reintegro con el importe de la línea. No se
-- borra ni se modifica la venta original.

-- 19. Precio congelado en líneas antiguas frente al precio vigente.
SELECT
    v.referencia_ticket,
    lv.numero_orden,
    p.referencia AS producto,
    lv.precio_unitario AS precio_cobrado,
    p.precio_venta AS precio_vigente
FROM linea_venta lv
JOIN venta v ON v.id = lv.venta_id
JOIN producto p ON p.id = lv.producto_id
WHERE p.referencia = 'FR-500'
ORDER BY v.referencia_ticket, lv.numero_orden;
-- Esperado: TICK-0001 y TICK-0003 conservan 3,50; TICK-0004 cobró 3,75.
-- El precio vigente del catálogo es 3,75 y no reescribe las líneas antiguas.

-- ============================================================
-- 2. Comprobaciones del trigger de historial de precios
-- ============================================================

-- 20. Situación de partida del historial.
SET @historial_antes = (SELECT COUNT(*) FROM historial_precio);

SELECT
    @historial_antes AS entradas_iniciales;
-- Esperado: 1 entrada (3,50 -> 3,75 generada al ejecutar 03_datos.sql).

-- 21. Guardar el mismo precio no debe crear una entrada.
UPDATE producto
SET precio_venta = 3.75
WHERE referencia = 'FR-500';

SELECT
    @historial_antes AS historial_antes,
    COUNT(*) AS historial_despues,
    CASE WHEN COUNT(*) = @historial_antes
         THEN 'OK: el mismo precio no generó historial'
         ELSE 'ERROR: se generó una entrada sin cambio de precio' END AS resultado
FROM historial_precio;

-- 22. Cambiar solo la descripción no debe crear una entrada.
SET @descripcion_original = (
    SELECT descripcion FROM producto WHERE referencia = 'FR-500'
);

UPDATE producto
SET descripcion = CONCAT(@descripcion_original, ' (prueba)')
WHERE referencia = 'FR-500';

SELECT
    @historial_antes AS historial_antes,
    COUNT(*) AS historial_despues,
    CASE WHEN COUNT(*) = @historial_antes
         THEN 'OK: cambiar la descripción no generó historial'
         ELSE 'ERROR: cambiar la descripción alteró el historial' END AS resultado
FROM historial_precio;

UPDATE producto
SET descripcion = @descripcion_original
WHERE referencia = 'FR-500';

-- 23. Dar de alta un producto no debe crear una entrada.
START TRANSACTION;

INSERT INTO producto
    (referencia, descripcion, precio_venta, estado, modalidad, formato_envase)
VALUES
    ('TMP-TRIGGER', 'Producto temporal para probar el trigger', 1.00,
     'ACTIVO', 'ENVASADO', 'Prueba');

SELECT
    @historial_antes AS historial_antes,
    COUNT(*) AS historial_despues,
    CASE WHEN COUNT(*) = @historial_antes
         THEN 'OK: el alta no generó historial'
         ELSE 'ERROR: el alta generó historial' END AS resultado
FROM historial_precio;

ROLLBACK;
-- El ALTA se deshace para no dejar datos de prueba.

-- 24. Un cambio real de precio SÍ debe crear una entrada.
START TRANSACTION;

UPDATE producto
SET precio_venta = 3.80
WHERE referencia = 'FR-500';

SELECT
    @historial_antes AS historial_antes,
    COUNT(*) AS historial_durante,
    (SELECT precio_venta FROM producto WHERE referencia = 'FR-500') AS precio_durante,
    CASE WHEN COUNT(*) = @historial_antes + 1
         THEN 'OK: el cambio real generó una entrada'
         ELSE 'ERROR: no se generó la entrada esperada' END AS resultado
FROM historial_precio;

-- La última entrada debe ser 3,75 -> 3,80.
SELECT precio_anterior, precio_nuevo
FROM historial_precio
ORDER BY id DESC
LIMIT 1;

ROLLBACK;
-- Si 3,80 se hubiera confirmado, el historial habría crecido; al deshacer,
-- deben desaparecer el precio nuevo y su entrada.

SELECT
    @historial_antes AS historial_antes,
    COUNT(*) AS historial_despues,
    (SELECT precio_venta FROM producto WHERE referencia = 'FR-500') AS precio_despues,
    CASE WHEN COUNT(*) = @historial_antes
              AND (SELECT precio_venta FROM producto WHERE referencia = 'FR-500') = 3.75
         THEN 'OK: ROLLBACK revirtió el precio y su entrada histórica'
         ELSE 'ERROR: el ROLLBACK no revirtió ambos cambios' END AS resultado
FROM historial_precio;

-- 25. Contenido actual del historial (solo la entrada generada por 03).
SELECT
    h.id,
    p.referencia AS producto,
    h.precio_anterior,
    h.precio_nuevo,
    h.fecha_hora
FROM historial_precio h
JOIN producto p ON p.id = h.producto_id
ORDER BY h.id;
-- Esperado: una sola fila, FR-500 de 3,50 a 3,75.

-- ============================================================
-- 3. Errores deliberados: restricciones que SÍ están garantizadas
-- ============================================================
-- Cada procedimiento declara un CONTINUE HANDLER: la sentencia que debe fallar
-- se ejecuta, se captura el error y se informa del SQLSTATE. Después se hace
-- ROLLBACK para no dejar rastro aunque algo se hubiera aceptado.

DELIMITER $$

DROP PROCEDURE IF EXISTS probar_codigo_estacion_duplicado$$
CREATE PROCEDURE probar_codigo_estacion_duplicado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO estacion (codigo, nombre, direccion, telefono, fecha_apertura)
    VALUES ('EST-001', 'Duplicada', 'Calle Falsa 1', '900000000', '2026-01-01');

    IF v_fallo THEN
        SELECT 'OK: el código de estación duplicado fue rechazado.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó un código de estación duplicado.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_referencia_producto_duplicada$$
CREATE PROCEDURE probar_referencia_producto_duplicada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO producto
        (referencia, descripcion, precio_venta, estado, modalidad, formato_envase)
    VALUES
        ('FR-500', 'Referencia repetida', 1.00, 'ACTIVO', 'ENVASADO', 'Prueba');

    IF v_fallo THEN
        SELECT 'OK: la referencia de producto duplicada fue rechazada.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó una referencia de producto duplicada.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_numero_tarjeta_duplicado$$
CREATE PROCEDURE probar_numero_tarjeta_duplicado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO tarjeta_fidelizacion (numero, fecha_emision, cliente_id, fecha_asignacion)
    VALUES ('TAR-001', '2026-01-10', NULL, NULL);

    IF v_fallo THEN
        SELECT 'OK: el número de tarjeta duplicado fue rechazado.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó un número de tarjeta duplicado.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_acuerdo_duplicado$$
CREATE PROCEDURE probar_acuerdo_duplicado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO acuerdo_suministro
        (proveedor_id, producto_id, referencia_proveedor, precio_compra, plazo_entrega_dias)
    VALUES
        ((SELECT id FROM proveedor WHERE codigo = 'PROV-N'),
         (SELECT id FROM producto WHERE referencia = 'FR-500'),
         'N-500-BIS', 3.00, 2);

    IF v_fallo THEN
        SELECT 'OK: repetir proveedor y producto en un acuerdo fue rechazado.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó un acuerdo repetido.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_inscripcion_duplicada$$
CREATE PROCEDURE probar_inscripcion_duplicada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO inscripcion_campania (campania_id, cliente_id, fecha_inscripcion)
    VALUES ((SELECT id FROM campania WHERE codigo = 'CAMP-VERANO'),
            (SELECT id FROM cliente WHERE codigo = 'CLI-001'),
            '2026-06-20');

    IF v_fallo THEN
        SELECT 'OK: la inscripción repetida fue rechazada.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó una inscripción repetida.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_orden_linea_duplicado$$
CREATE PROCEDURE probar_orden_linea_duplicado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO linea_venta
        (venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe)
    VALUES
        ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0001'),
         (SELECT id FROM producto WHERE referencia = 'FR-500'),
         1, 1.000, 3.50, 3.50);

    IF v_fallo THEN
        SELECT 'OK: el número de orden repetido en la venta fue rechazado.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó un número de orden repetido.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_surtidor_numero_duplicado$$
CREATE PROCEDURE probar_surtidor_numero_duplicado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO surtidor
        (estacion_id, codigo_equipo, numero_visible, tipo_combustible, estado_servicio)
    VALUES
        ((SELECT id FROM estacion WHERE codigo = 'EST-001'),
         'EQ-999', 1, 'DIESEL', 'OPERATIVO');

    IF v_fallo THEN
        SELECT 'OK: el número visible repetido en la estación fue rechazado.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó un número visible repetido.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_estacion_inexistente$$
CREATE PROCEDURE probar_estacion_inexistente()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO venta
        (referencia_ticket, estacion_id, empleado_id, cliente_id,
         fecha_hora, estado, importe_total)
    VALUES
        ('TICK-FK-999', 999999,
         (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
         NULL, NOW(), 'BORRADOR', 0.00);

    IF v_fallo THEN
        SELECT 'OK: la estación inexistente fue rechazada por la FK.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó una venta con estación inexistente.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_precio_cero$$
CREATE PROCEDURE probar_precio_cero()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO producto
        (referencia, descripcion, precio_venta, estado, modalidad, formato_envase)
    VALUES
        ('TMP-PRECIO-CERO', 'Producto con precio cero', 0.00,
         'ACTIVO', 'ENVASADO', 'Prueba');

    IF v_fallo THEN
        SELECT 'OK: el precio cero fue rechazado por el CHECK.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó un producto con precio cero.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_incidencia_sin_responsable$$
CREATE PROCEDURE probar_incidencia_sin_responsable()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO incidencia
        (referencia, estacion_id, empleado_responsable_id, descripcion,
         fecha_hora_apertura, estado)
    VALUES
        ('INC-PRUEBA-SIN-RESP', (SELECT id FROM estacion WHERE codigo = 'EST-001'),
         NULL, 'Incidencia en curso sin responsable', NOW(), 'EN_CURSO');

    IF v_fallo THEN
        SELECT 'OK: una incidencia EN_CURSO sin responsable fue rechazada.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó una incidencia EN_CURSO sin responsable.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_empleado_sin_contacto$$
CREATE PROCEDURE probar_empleado_sin_contacto()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO empleado
        (codigo, dni, nombre, telefono, email, fecha_incorporacion,
         estacion_id, supervisor_id)
    VALUES
        ('EMP-999', '99999999Z', 'Empleado sin contacto', NULL, NULL,
         '2026-01-01', (SELECT id FROM estacion WHERE codigo = 'EST-001'), NULL);

    IF v_fallo THEN
        SELECT 'OK: el empleado sin teléfono ni email fue rechazado.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó un empleado sin ningún contacto.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_autosupervision$$
CREATE PROCEDURE probar_autosupervision()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    UPDATE empleado
    SET supervisor_id = id
    WHERE codigo = 'EMP-001';

    IF v_fallo THEN
        SELECT 'OK: la auto-supervisión fue rechazada por el CHECK.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ERROR: se aceptó que un empleado se supervisara a sí mismo.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DELIMITER ;

CALL probar_codigo_estacion_duplicado();
CALL probar_referencia_producto_duplicada();
CALL probar_numero_tarjeta_duplicado();
CALL probar_acuerdo_duplicado();
CALL probar_inscripcion_duplicada();
CALL probar_orden_linea_duplicado();
CALL probar_surtidor_numero_duplicado();
CALL probar_estacion_inexistente();
CALL probar_precio_cero();
CALL probar_incidencia_sin_responsable();
CALL probar_empleado_sin_contacto();
CALL probar_autosupervision();

DROP PROCEDURE IF EXISTS probar_codigo_estacion_duplicado;
DROP PROCEDURE IF EXISTS probar_referencia_producto_duplicada;
DROP PROCEDURE IF EXISTS probar_numero_tarjeta_duplicado;
DROP PROCEDURE IF EXISTS probar_acuerdo_duplicado;
DROP PROCEDURE IF EXISTS probar_inscripcion_duplicada;
DROP PROCEDURE IF EXISTS probar_orden_linea_duplicado;
DROP PROCEDURE IF EXISTS probar_surtidor_numero_duplicado;
DROP PROCEDURE IF EXISTS probar_estacion_inexistente;
DROP PROCEDURE IF EXISTS probar_precio_cero;
DROP PROCEDURE IF EXISTS probar_incidencia_sin_responsable;
DROP PROCEDURE IF EXISTS probar_empleado_sin_contacto;
DROP PROCEDURE IF EXISTS probar_autosupervision;

-- ============================================================
-- 4. Reglas pendientes: SQL las acepta y deben validarse en Java/JDBC
-- ============================================================
-- Estos procedimientos no buscan un error: comprueban que la base de datos
-- NO protege todavía la regla. Siempre terminan con ROLLBACK, así que no
-- queda ningún dato modificado. Se informa en voz alta de la limitación.

DELIMITER $$

DROP PROCEDURE IF EXISTS probar_solape_funciones_aceptado$$
CREATE PROCEDURE probar_solape_funciones_aceptado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO asignacion_funcion (empleado_id, funcion_id, desde, hasta)
    VALUES
        ((SELECT id FROM empleado WHERE codigo = 'EMP-001'),
         (SELECT id FROM funcion WHERE codigo = 'FUN-CAJ'),
         '2022-06-01 00:00:00', NULL);

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, SQL no debería impedir el solape.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: periodo solapado. Lo valida Empleado.asignarFuncion y deberá repetirse en JDBC.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_ciclo_supervision_aceptado$$
CREATE PROCEDURE probar_ciclo_supervision_aceptado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE v_supervisor INT;
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    SET v_supervisor = (SELECT id FROM empleado WHERE codigo = 'EMP-005');
    UPDATE empleado
    SET supervisor_id = v_supervisor
    WHERE codigo = 'EMP-001';

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, el CHECK solo impide la auto-supervisión.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: ciclo indirecto EMP-001 -> EMP-005 -> EMP-003 -> EMP-001. Lo rechaza Empleado.setSupervisor.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_devolucion_excesiva_aceptada$$
CREATE PROCEDURE probar_devolucion_excesiva_aceptada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE v_linea INT;
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    SET v_linea = (
        SELECT lv.id
        FROM linea_venta lv
        JOIN venta v ON v.id = lv.venta_id
        WHERE v.referencia_ticket = 'TICK-0001' AND lv.numero_orden = 2
    );
    INSERT INTO devolucion
        (linea_venta_id, empleado_id, cantidad, motivo, fecha_hora,
         importe_reintegrado, apta_venta)
    VALUES
        (v_linea, (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
         1.000, 'Devolución por encima de lo comprado', NOW(), 7.19, 0);

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, SQL no suma las devoluciones anteriores.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: se devuelve 1,000 kg de una línea de 1,250 kg ya devuelta. Lo impide LineaVenta.puedeDevolver.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_incidencia_otra_estacion_aceptada$$
CREATE PROCEDURE probar_incidencia_otra_estacion_aceptada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO incidencia
        (referencia, estacion_id, empleado_responsable_id, descripcion,
         fecha_hora_apertura, estado)
    VALUES
        ('INC-PRUEBA-EST', (SELECT id FROM estacion WHERE codigo = 'EST-001'),
         (SELECT id FROM empleado WHERE codigo = 'EMP-003'),
         'Responsable de otra estación', NOW(), 'EN_CURSO');

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, SQL no compara las dos estaciones.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: incidencia de EST-001 con responsable de EST-002. Lo valida Incidencia.asignarResponsable.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_inscripcion_fuera_fechas_aceptada$$
CREATE PROCEDURE probar_inscripcion_fuera_fechas_aceptada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO inscripcion_campania (campania_id, cliente_id, fecha_inscripcion)
    VALUES
        ((SELECT id FROM campania WHERE codigo = 'CAMP-PRIMAVERA'),
         (SELECT id FROM cliente WHERE codigo = 'CLI-006'),
         '2026-12-15');

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, el CHECK no puede leer las fechas de campania.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: inscripción el 2026-12-15 en una campaña que acaba el 2026-05-31. Lo valida InscripcionCampania.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_cobros_no_cuadran_aceptado$$
CREATE PROCEDURE probar_cobros_no_cuadran_aceptado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO cobro (venta_id, importe, fecha_hora, medio_pago)
    VALUES
        ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0005'),
         1.00, NOW(), 'EFECTIVO');
    UPDATE venta
    SET estado = 'PAGADA'
    WHERE referencia_ticket = 'TICK-0005';

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, SQL no suma los cobros.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: venta PAGADA con 6,00 cobrados de 10,35. Lo valida Venta.confirmarPago.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_venta_sin_lineas_aceptada$$
CREATE PROCEDURE probar_venta_sin_lineas_aceptada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO venta
        (referencia_ticket, estacion_id, empleado_id, cliente_id,
         fecha_hora, estado, importe_total)
    VALUES
        ('TICK-PRUEBA-SIN-LINEAS',
         (SELECT id FROM estacion WHERE codigo = 'EST-001'),
         (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
         NULL, NOW(), 'BORRADOR', 0.00);

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, SQL no exige líneas.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: venta sin ninguna línea. Lo comprueba Venta.registrar y la transacción JDBC.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_condicion_ausente_aceptada$$
CREATE PROCEDURE probar_condicion_ausente_aceptada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO asignacion_funcion (empleado_id, funcion_id, desde, hasta)
    VALUES
        ((SELECT id FROM empleado WHERE codigo = 'EMP-004'),
         (SELECT id FROM funcion WHERE codigo = 'FUN-CAJ'),
         '2026-02-01 00:00:00', NULL);

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, no hay FK entre asignación y condición.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: periodo de cajero sin fila en condicion_cajero. La aplicación debe crear las dos juntas.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_proveedor_sin_acuerdo_aceptado$$
CREATE PROCEDURE probar_proveedor_sin_acuerdo_aceptado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO proveedor
        (codigo, identificacion_fiscal, razon_social, telefono, email)
    VALUES
        ('PROV-PRUEBA', 'B99999999', 'Proveedor sin acuerdo', '900000000', NULL);

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, SQL no exige un acuerdo por proveedor.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: proveedor sin ningún acuerdo. Lo comprueba estaCompleto() y la transacción JDBC.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_producto_sin_acuerdo_aceptado$$
CREATE PROCEDURE probar_producto_sin_acuerdo_aceptado()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO producto
        (referencia, descripcion, precio_venta, estado, modalidad, formato_envase)
    VALUES
        ('PROD-PRUEBA', 'Producto sin acuerdo', 1.00,
         'ACTIVO', 'ENVASADO', 'Prueba');

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, SQL no exige un acuerdo por producto.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: producto sin ningún acuerdo. Lo comprueba estaCompleto() y la transacción JDBC.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_estacion_sin_surtidores_aceptada$$
CREATE PROCEDURE probar_estacion_sin_surtidores_aceptada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    DELETE FROM surtidor WHERE codigo_equipo = 'EQ-006';

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, la FK permite borrar el surtidor.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: EST-003 se quedó sin surtidores. Estacion.quitarSurtidor y JDBC deben impedirlo.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DROP PROCEDURE IF EXISTS probar_cantidad_envasado_decimal_aceptada$$
CREATE PROCEDURE probar_cantidad_envasado_decimal_aceptada()
BEGIN
    DECLARE v_fallo BOOLEAN DEFAULT FALSE;
    DECLARE v_sqlstate CHAR(5) DEFAULT '00000';
    DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
    BEGIN
        SET v_fallo = TRUE;
        GET DIAGNOSTICS CONDITION 1 v_sqlstate = RETURNED_SQLSTATE;
    END;

    START TRANSACTION;
    INSERT INTO linea_venta
        (venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe)
    VALUES
        ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0004'),
         (SELECT id FROM producto WHERE referencia = 'FR-500'),
         3, 0.500, 3.75, 1.88);

    IF v_fallo THEN
        SELECT 'RECHAZADO: revisar este resultado, el CHECK solo exige cantidad > 0.' AS resultado,
               v_sqlstate AS sqlstate_obtenido;
    ELSE
        SELECT 'ACEPTADO POR SQL: media bolsa de un producto envasado. Lo valida Producto.validarCantidad.' AS resultado;
    END IF;
    ROLLBACK;
END$$

DELIMITER ;

CALL probar_solape_funciones_aceptado();
CALL probar_ciclo_supervision_aceptado();
CALL probar_devolucion_excesiva_aceptada();
CALL probar_incidencia_otra_estacion_aceptada();
CALL probar_inscripcion_fuera_fechas_aceptada();
CALL probar_cobros_no_cuadran_aceptado();
CALL probar_venta_sin_lineas_aceptada();
CALL probar_condicion_ausente_aceptada();
CALL probar_proveedor_sin_acuerdo_aceptado();
CALL probar_producto_sin_acuerdo_aceptado();
CALL probar_estacion_sin_surtidores_aceptada();
CALL probar_cantidad_envasado_decimal_aceptada();

DROP PROCEDURE IF EXISTS probar_solape_funciones_aceptado;
DROP PROCEDURE IF EXISTS probar_ciclo_supervision_aceptado;
DROP PROCEDURE IF EXISTS probar_devolucion_excesiva_aceptada;
DROP PROCEDURE IF EXISTS probar_incidencia_otra_estacion_aceptada;
DROP PROCEDURE IF EXISTS probar_inscripcion_fuera_fechas_aceptada;
DROP PROCEDURE IF EXISTS probar_cobros_no_cuadran_aceptado;
DROP PROCEDURE IF EXISTS probar_venta_sin_lineas_aceptada;
DROP PROCEDURE IF EXISTS probar_condicion_ausente_aceptada;
DROP PROCEDURE IF EXISTS probar_proveedor_sin_acuerdo_aceptado;
DROP PROCEDURE IF EXISTS probar_producto_sin_acuerdo_aceptado;
DROP PROCEDURE IF EXISTS probar_estacion_sin_surtidores_aceptada;
DROP PROCEDURE IF EXISTS probar_cantidad_envasado_decimal_aceptada;

-- ============================================================
-- 5. Resumen final
-- ============================================================

SELECT
    (SELECT COUNT(*) FROM historial_precio) AS entradas_historial,
    (SELECT COUNT(*) FROM proveedor p
      LEFT JOIN acuerdo_suministro a ON a.proveedor_id = p.id
      WHERE a.id IS NULL) AS proveedores_sin_acuerdo,
    (SELECT COUNT(*) FROM producto pr
      LEFT JOIN acuerdo_suministro a ON a.producto_id = pr.id
      WHERE a.id IS NULL) AS productos_sin_acuerdo,
    (SELECT COUNT(*) FROM estacion e
      LEFT JOIN surtidor s ON s.estacion_id = e.id
      WHERE s.id IS NULL) AS estaciones_sin_surtidor;
-- Esperado: 1 entrada de historial y los tres contadores a cero. Las reglas
-- pendientes no se han "arreglado" en la base de datos: solo se comprueba que
-- los datos de 03 son coherentes y que el esquema aún no las impone.
--
-- Aviso 1 del esquema (alta conjunta estación + ficha) no se puede demostrar
-- con una sentencia suelta: al ser una relación 1:1, primero se inserta la
-- estación y después su ficha. La transacción JDBC deberá hacerlo de forma
-- atómica; se explica en la documentación y no se simula con referencias
-- circulares.
