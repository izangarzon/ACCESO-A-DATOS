-- Datos de ejemplo para gasolinera_mysql.
-- Ejecutar después de 01_esquema.sql y 02_triggers.sql, sobre un entorno vacío.
-- Se usan los códigos de negocio en subconsultas para no depender de los valores
-- AUTO_INCREMENT, igual que en el resto de scripts del módulo.
USE gasolinera_mysql;
SET NAMES utf8mb4;

-- ============================================================
-- 1. Estaciones, configuración de facturación y surtidores
-- ============================================================

-- Cinco estaciones. EST-001 tiene varios equipos y se conserva uno averiado.
INSERT INTO estacion (codigo, nombre, direccion, telefono, fecha_apertura) VALUES
    ('EST-001', 'Gasolinera Norte', 'Calle Mayor 10', '910000001', '2010-05-15'),
    ('EST-002', 'Gasolinera Sur', 'Avenida del Sur 25', '910000002', '2018-09-01'),
    ('EST-003', 'Gasolinera Este', 'Camino del Este 5', '910000003', '2021-03-10'),
    ('EST-004', 'Gasolinera Oeste', 'Paseo del Oeste 8', '910000004', '2022-11-20'),
    ('EST-005', 'Gasolinera Centro', 'Plaza Central 3', '910000005', '2024-06-01');

-- Cada estación tiene exactamente una ficha de facturación.
INSERT INTO configuracion_facturacion
    (codigo, estacion_id, serie_tickets, siguiente_numero, texto_pie)
VALUES
    ('CFG-001', (SELECT id FROM estacion WHERE codigo = 'EST-001'),
     'TN', 11, 'Gracias por su visita'),
    ('CFG-002', (SELECT id FROM estacion WHERE codigo = 'EST-002'),
     'TS', 6, 'Atención al cliente: 910000002'),
    ('CFG-003', (SELECT id FROM estacion WHERE codigo = 'EST-003'),
     'TE', 3, 'Conserve su ticket'),
    ('CFG-004', (SELECT id FROM estacion WHERE codigo = 'EST-004'),
     'TO', 1, 'Gracias por repostar'),
    ('CFG-005', (SELECT id FROM estacion WHERE codigo = 'EST-005'),
     'TC', 1, 'Le atendemos en caja');

-- La estación Norte tiene varios equipos; una estación conserva un surtidor
-- averiado para demostrar que sigue perteneciendo a ella.
INSERT INTO surtidor
    (estacion_id, codigo_equipo, numero_visible, tipo_combustible, estado_servicio)
VALUES
    ((SELECT id FROM estacion WHERE codigo = 'EST-001'),
     'EQ-001', 1, 'GASOLINA_95', 'OPERATIVO'),
    ((SELECT id FROM estacion WHERE codigo = 'EST-001'),
     'EQ-002', 2, 'DIESEL', 'AVERIADO'),
    ((SELECT id FROM estacion WHERE codigo = 'EST-001'),
     'EQ-003', 3, 'GASOLINA_98', 'MANTENIMIENTO'),
    ((SELECT id FROM estacion WHERE codigo = 'EST-002'),
     'EQ-004', 1, 'GASOLINA_95', 'OPERATIVO'),
    ((SELECT id FROM estacion WHERE codigo = 'EST-002'),
     'EQ-005', 2, 'DIESEL', 'OPERATIVO'),
    ((SELECT id FROM estacion WHERE codigo = 'EST-003'),
     'EQ-006', 1, 'GASOLINA_98', 'OPERATIVO'),
    ((SELECT id FROM estacion WHERE codigo = 'EST-004'),
     'EQ-007', 1, 'DIESEL', 'OPERATIVO'),
    ((SELECT id FROM estacion WHERE codigo = 'EST-005'),
     'EQ-008', 1, 'GASOLINA_95', 'OPERATIVO');

-- ============================================================
-- 2. Personal: empleados, funciones, periodos y condiciones
-- ============================================================

-- Primero los empleados sin supervisor, para poder referenciarlos después.
INSERT INTO empleado
    (codigo, dni, nombre, telefono, email, fecha_incorporacion, estacion_id, supervisor_id)
VALUES
    ('EMP-001', '11111111A', 'Ana Supervisora', '600111111',
     'ana@estacion.example', '2019-03-01',
     (SELECT id FROM estacion WHERE codigo = 'EST-001'), NULL),
    ('EMP-004', '44444444D', 'Pedro Responsable', '600444444',
     'pedro@estacion.example', '2023-04-01',
     (SELECT id FROM estacion WHERE codigo = 'EST-002'), NULL),
    ('EMP-006', '66666666F', 'Iván Sin Función', NULL,
     'ivan@estacion.example', '2025-09-01',
     (SELECT id FROM estacion WHERE codigo = 'EST-003'), NULL);

-- Ana supervisa a Luis y a Marta; Marta supervisa a Nuria.
INSERT INTO empleado
    (codigo, dni, nombre, telefono, email, fecha_incorporacion, estacion_id, supervisor_id)
VALUES
    ('EMP-002', '22222222B', 'Luis Jefe', '600222222', NULL, '2021-06-15',
     (SELECT id FROM estacion WHERE codigo = 'EST-001'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001')),
    ('EMP-003', '33333333C', 'Marta Cajera', NULL,
     'marta@estacion.example', '2022-01-10',
     (SELECT id FROM estacion WHERE codigo = 'EST-002'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'));

INSERT INTO empleado
    (codigo, dni, nombre, telefono, email, fecha_incorporacion, estacion_id, supervisor_id)
VALUES
    ('EMP-005', '55555555E', 'Nuria Expendedora', '600555555', NULL, '2024-02-20',
     (SELECT id FROM estacion WHERE codigo = 'EST-003'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-003'));

-- Catálogo de los cuatro tipos de función.
INSERT INTO funcion (codigo, nombre, descripcion, tipo) VALUES
    ('FUN-CAJ', 'Cajero', 'Atención en caja y cobro.', 'CAJERO'),
    ('FUN-EXP', 'Expendedor', 'Suministro de combustible.', 'EXPENDEDOR'),
    ('FUN-RTI', 'Responsable de tienda', 'Gestión de la tienda.', 'RESPONSABLE_TIENDA'),
    ('FUN-JEF', 'Jefe de estación', 'Dirección de la estación.', 'JEFE_ESTACION');

-- Periodos de función. Ana tiene cajero y expendedor a la vez; Iván no tiene
-- ninguna función. Luis fue jefe, pasó a responsable de tienda y volvió a ser
-- jefe con otro nivel, sin solapar periodos de la misma función.
INSERT INTO asignacion_funcion (empleado_id, funcion_id, desde, hasta) VALUES
    ((SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-CAJ'),
     '2022-01-01 00:00:00', NULL),
    ((SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-EXP'),
     '2023-01-01 00:00:00', NULL),
    ((SELECT id FROM empleado WHERE codigo = 'EMP-002'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-JEF'),
     '2023-01-01 00:00:00', '2024-06-30 23:59:59'),
    ((SELECT id FROM empleado WHERE codigo = 'EMP-002'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-RTI'),
     '2024-07-01 00:00:00', '2025-12-31 23:59:59'),
    ((SELECT id FROM empleado WHERE codigo = 'EMP-002'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-JEF'),
     '2026-01-01 00:00:00', NULL),
    ((SELECT id FROM empleado WHERE codigo = 'EMP-003'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-CAJ'),
     '2022-02-01 00:00:00', NULL),
    ((SELECT id FROM empleado WHERE codigo = 'EMP-004'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-RTI'),
     '2025-01-01 00:00:00', NULL),
    ((SELECT id FROM empleado WHERE codigo = 'EMP-005'),
     (SELECT id FROM funcion WHERE codigo = 'FUN-EXP'),
     '2024-03-01 00:00:00', NULL);

-- Condiciones propias de cada periodo, una fila por asignación.
INSERT INTO condicion_cajero (asignacion_id, limite_devoluciones) VALUES
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-001' AND f.codigo = 'FUN-CAJ'
        AND af.desde = '2022-01-01 00:00:00'), 150.00),
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-003' AND f.codigo = 'FUN-CAJ'
        AND af.desde = '2022-02-01 00:00:00'), 100.00);

INSERT INTO condicion_expendedor
    (asignacion_id, numero_acreditacion, caducidad_acreditacion)
VALUES
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-001' AND f.codigo = 'FUN-EXP'
        AND af.desde = '2023-01-01 00:00:00'), 'ACR-123', '2027-06-30'),
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-005' AND f.codigo = 'FUN-EXP'
        AND af.desde = '2024-03-01 00:00:00'), 'ACR-456', '2026-12-31');

INSERT INTO condicion_responsable_tienda (asignacion_id, presupuesto_compras) VALUES
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-002' AND f.codigo = 'FUN-RTI'
        AND af.desde = '2024-07-01 00:00:00'), 5000.00),
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-004' AND f.codigo = 'FUN-RTI'
        AND af.desde = '2025-01-01 00:00:00'), 3000.00);

INSERT INTO condicion_jefe_estacion (asignacion_id, nivel_autorizacion) VALUES
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-002' AND f.codigo = 'FUN-JEF'
        AND af.desde = '2023-01-01 00:00:00'), 2),
    ((SELECT af.id
      FROM asignacion_funcion af
      JOIN empleado e ON e.id = af.empleado_id
      JOIN funcion f ON f.id = af.funcion_id
      WHERE e.codigo = 'EMP-002' AND f.codigo = 'FUN-JEF'
        AND af.desde = '2026-01-01 00:00:00'), 3);

-- ============================================================
-- 3. Clientes y tarjetas de fidelización
-- ============================================================

-- Todos los clientes tienen al menos un medio de contacto.
INSERT INTO cliente (codigo, nombre, telefono, email, matricula) VALUES
    ('CLI-001', 'Ana Ruiz', '600111111', NULL, '1234ABC'),
    ('CLI-002', 'Luis Gómez', NULL, 'luis@correo.example', NULL),
    ('CLI-003', 'Marta Pérez', '600333333', 'marta@correo.example', '5678DEF'),
    ('CLI-004', 'Pedro Sanz', '600444444', NULL, NULL),
    ('CLI-005', 'Nuria López', NULL, 'nuria@correo.example', '9012GHI'),
    ('CLI-006', 'Sofía Vidal', '600666666', NULL, NULL);

-- Lote de tarjetas: algunas entregadas y otras todavía sin titular.
INSERT INTO tarjeta_fidelizacion
    (numero, fecha_emision, cliente_id, fecha_asignacion)
VALUES
    ('TAR-001', '2026-01-10', (SELECT id FROM cliente WHERE codigo = 'CLI-001'),
     '2026-02-01'),
    ('TAR-002', '2026-01-10', (SELECT id FROM cliente WHERE codigo = 'CLI-002'),
     '2026-02-01'),
    ('TAR-003', '2026-01-10', NULL, NULL),
    ('TAR-004', '2026-01-10', (SELECT id FROM cliente WHERE codigo = 'CLI-003'),
     '2026-03-01'),
    ('TAR-005', '2026-02-15', NULL, NULL);

-- ============================================================
-- 4. Productos, proveedores y acuerdos de suministro
-- ============================================================

-- Productos de las dos modalidades y un producto retirado que se conserva
-- por trazabilidad. La modalidad no cambia nunca.
INSERT INTO producto
    (referencia, descripcion, precio_venta, estado, modalidad,
     formato_envase, precision_pesada)
VALUES
    ('FR-500', 'Frutos secos, bolsa 500 g', 3.50, 'ACTIVO', 'ENVASADO',
     'Bolsa 500 g', NULL),
    ('FR-1000', 'Frutos secos, bolsa 1 kg', 6.75, 'ACTIVO', 'ENVASADO',
     'Bolsa 1 kg', NULL),
    ('FR-GRANEL', 'Frutos secos a granel', 7.19, 'ACTIVO', 'GRANEL',
     NULL, 2),
    ('AG-1500', 'Agua mineral, botella 1,5 L', 1.20, 'ACTIVO', 'ENVASADO',
     'Botella 1,5 L', NULL),
    ('CH-GRANEL', 'Chocolate a granel', 12.50, 'ACTIVO', 'GRANEL',
     NULL, 3),
    ('FR-ANTIGUO', 'Envase antiguo de frutos secos', 2.00, 'RETIRADO', 'ENVASADO',
     'Bolsa 250 g', NULL);

-- Todos los proveedores registrados tienen al menos un acuerdo.
INSERT INTO proveedor
    (codigo, identificacion_fiscal, razon_social, telefono, email)
VALUES
    ('PROV-N', 'B12345678', 'Distribuidora Norte, S.L.', '912345678',
     'pedidos@norte.example'),
    ('PROV-S', 'B23456789', 'Suministros Sur, S.L.', NULL,
     'pedidos@sur.example'),
    ('PROV-E', 'B34567890', 'Almacenes Este, S.L.', '933445566', NULL),
    ('PROV-O', 'B45678901', 'Proveedora Oeste, S.A.', '944556677',
     'ventas@oeste.example'),
    ('PROV-C', 'B56789012', 'Comercial Centro, S.L.', '915556677', NULL);

-- Acuerdos: un proveedor puede suministrar varios productos y un producto
-- puede comprarse a varios proveedores. El producto retirado conserva su
-- último acuerdo.
INSERT INTO acuerdo_suministro
    (proveedor_id, producto_id, referencia_proveedor, precio_compra, plazo_entrega_dias)
VALUES
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-N'),
     (SELECT id FROM producto WHERE referencia = 'FR-500'), 'N-500', 2.90, 2),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-N'),
     (SELECT id FROM producto WHERE referencia = 'FR-GRANEL'), 'N-GR', 5.80, 3),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-N'),
     (SELECT id FROM producto WHERE referencia = 'AG-1500'), 'N-AG', 0.60, 2),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-S'),
     (SELECT id FROM producto WHERE referencia = 'FR-500'), 'S-500', 2.75, 1),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-S'),
     (SELECT id FROM producto WHERE referencia = 'FR-1000'), 'S-1000', 5.40, 2),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-S'),
     (SELECT id FROM producto WHERE referencia = 'FR-ANTIGUO'), 'S-ANT', 1.50, 4),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-E'),
     (SELECT id FROM producto WHERE referencia = 'FR-500'), 'E-500', 2.80, 4),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-E'),
     (SELECT id FROM producto WHERE referencia = 'CH-GRANEL'), 'E-CH', 9.50, 5),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-O'),
     (SELECT id FROM producto WHERE referencia = 'CH-GRANEL'), 'O-CH', 9.80, 3),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-O'),
     (SELECT id FROM producto WHERE referencia = 'AG-1500'), 'O-AG', 0.65, 3),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-O'),
     (SELECT id FROM producto WHERE referencia = 'FR-1000'), 'O-1000', 5.60, 4),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-C'),
     (SELECT id FROM producto WHERE referencia = 'FR-1000'), 'C-1000', 5.50, 3),
    ((SELECT id FROM proveedor WHERE codigo = 'PROV-C'),
     (SELECT id FROM producto WHERE referencia = 'AG-1500'), 'C-AG', 0.62, 2);

-- ============================================================
-- 5. Campañas promocionales e inscripciones
-- ============================================================

-- CAMP-SIN se registra sin ningún inscrito. El cliente Sofía no participa
-- en ninguna campaña.
INSERT INTO campania
    (codigo, nombre, descripcion, fecha_inicio, fecha_fin)
VALUES
    ('CAMP-PRIMAVERA', 'Primavera 2026', 'Promoción de primavera',
     '2026-03-01', '2026-05-31'),
    ('CAMP-VERANO', 'Verano 2026', 'Descuentos de verano',
     '2026-06-01', '2026-08-31'),
    ('CAMP-SIN', 'Campaña sin inscritos', 'Pendiente de lanzamiento',
     '2026-09-01', '2026-09-30'),
    ('CAMP-OCTUBRE', 'Octubre 2026', 'Promoción de otoño',
     '2026-10-01', '2026-10-31'),
    ('CAMP-NAVIDAD', 'Navidad 2026', 'Promoción navideña',
     '2026-12-01', '2026-12-31');

INSERT INTO inscripcion_campania (campania_id, cliente_id, fecha_inscripcion) VALUES
    ((SELECT id FROM campania WHERE codigo = 'CAMP-PRIMAVERA'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-003'), '2026-04-10'),
    ((SELECT id FROM campania WHERE codigo = 'CAMP-VERANO'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-001'), '2026-06-15'),
    ((SELECT id FROM campania WHERE codigo = 'CAMP-VERANO'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-002'), '2026-07-02'),
    ((SELECT id FROM campania WHERE codigo = 'CAMP-VERANO'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-005'), '2026-07-10'),
    ((SELECT id FROM campania WHERE codigo = 'CAMP-OCTUBRE'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-004'), '2026-10-05'),
    ((SELECT id FROM campania WHERE codigo = 'CAMP-NAVIDAD'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-001'), '2026-12-05'),
    ((SELECT id FROM campania WHERE codigo = 'CAMP-NAVIDAD'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-003'), '2026-12-20');

-- ============================================================
-- 6. Ventas anteriores al cambio de precio
-- ============================================================

-- TICK-0001: venta identificada, pagada con dos cobros.
-- TICK-0002: venta anónima pagada en efectivo.
-- TICK-0003: venta identificada pagada con tarjeta.
INSERT INTO venta
    (referencia_ticket, estacion_id, empleado_id, cliente_id,
     fecha_hora, estado, importe_total)
VALUES
    ('TICK-0001', (SELECT id FROM estacion WHERE codigo = 'EST-001'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-002'),
     '2026-06-10 10:15:00', 'PAGADA', 15.99),
    ('TICK-0002', (SELECT id FROM estacion WHERE codigo = 'EST-002'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-003'), NULL,
     '2026-06-12 12:30:00', 'PAGADA', 10.35),
    ('TICK-0003', (SELECT id FROM estacion WHERE codigo = 'EST-001'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-002'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-001'),
     '2026-06-15 17:45:00', 'PAGADA', 6.63);

INSERT INTO linea_venta
    (venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe)
VALUES
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0001'),
     (SELECT id FROM producto WHERE referencia = 'FR-500'),
     1, 2.000, 3.50, 7.00),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0001'),
     (SELECT id FROM producto WHERE referencia = 'FR-GRANEL'),
     2, 1.250, 7.19, 8.99),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0002'),
     (SELECT id FROM producto WHERE referencia = 'FR-1000'),
     1, 1.000, 6.75, 6.75),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0002'),
     (SELECT id FROM producto WHERE referencia = 'AG-1500'),
     2, 3.000, 1.20, 3.60),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0003'),
     (SELECT id FROM producto WHERE referencia = 'CH-GRANEL'),
     1, 0.250, 12.50, 3.13),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0003'),
     (SELECT id FROM producto WHERE referencia = 'FR-500'),
     2, 1.000, 3.50, 3.50);

INSERT INTO cobro (venta_id, importe, fecha_hora, medio_pago) VALUES
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0001'),
     10.00, '2026-06-10 10:16:00', 'EFECTIVO'),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0001'),
     5.99, '2026-06-10 10:17:00', 'TARJETA'),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0002'),
     10.35, '2026-06-12 12:31:00', 'EFECTIVO'),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0003'),
     6.63, '2026-06-15 17:46:00', 'TARJETA');

-- Devoluciones sucesivas de la línea 2 de TICK-0001 (1,25 kg a 7,19 €).
-- La suma devuelta coincide con la cantidad y el importe de la línea.
-- El último reintegro se ajusta a 3,23 (en vez de 3,24) para que el total
-- reintegrado no supere los 8,99 € de la línea por efecto del redondeo.
INSERT INTO devolucion
    (linea_venta_id, empleado_id, cantidad, motivo, fecha_hora,
     importe_reintegrado, apta_venta)
VALUES
    ((SELECT lv.id FROM linea_venta lv
      JOIN venta v ON v.id = lv.venta_id
      WHERE v.referencia_ticket = 'TICK-0001' AND lv.numero_orden = 2),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     0.500, 'Exceso de peso', '2026-06-11 09:00:00', 3.60, 0),
    ((SELECT lv.id FROM linea_venta lv
      JOIN venta v ON v.id = lv.venta_id
      WHERE v.referencia_ticket = 'TICK-0001' AND lv.numero_orden = 2),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     0.300, 'Producto dañado', '2026-06-11 10:00:00', 2.16, 0),
    ((SELECT lv.id FROM linea_venta lv
      JOIN venta v ON v.id = lv.venta_id
      WHERE v.referencia_ticket = 'TICK-0001' AND lv.numero_orden = 2),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     0.450, 'Último resto de la pesada', '2026-06-12 09:00:00', 3.23, 0);

-- Devoluciones sucesivas de la línea 1 (2 bolsas a 3,50 €).
INSERT INTO devolucion
    (linea_venta_id, empleado_id, cantidad, motivo, fecha_hora,
     importe_reintegrado, apta_venta)
VALUES
    ((SELECT lv.id FROM linea_venta lv
      JOIN venta v ON v.id = lv.venta_id
      WHERE v.referencia_ticket = 'TICK-0001' AND lv.numero_orden = 1),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     1.000, 'Envase roto', '2026-06-12 11:00:00', 3.50, 1),
    ((SELECT lv.id FROM linea_venta lv
      JOIN venta v ON v.id = lv.venta_id
      WHERE v.referencia_ticket = 'TICK-0001' AND lv.numero_orden = 1),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     1.000, 'Cliente cambia de opinión', '2026-06-13 12:00:00', 3.50, 0);

-- ============================================================
-- 7. Cambio real de precio (lo registra el trigger de 02_triggers.sql)
-- ============================================================

-- El trigger guarda automáticamente 3,50 -> 3,75 en historial_precio.
-- Las líneas de TICK-0001 y TICK-0003 conservan el precio anterior porque
-- cada línea guarda el precio realmente cobrado.
UPDATE producto
SET precio_venta = 3.75
WHERE referencia = 'FR-500';

-- ============================================================
-- 8. Ventas posteriores al cambio de precio
-- ============================================================

-- TICK-0004: venta anónima con el precio nuevo de FR-500.
-- TICK-0005: venta identificada pendiente de pago, con un cobro parcial.
INSERT INTO venta
    (referencia_ticket, estacion_id, empleado_id, cliente_id,
     fecha_hora, estado, importe_total)
VALUES
    ('TICK-0004', (SELECT id FROM estacion WHERE codigo = 'EST-003'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-005'), NULL,
     '2026-07-01 09:05:00', 'PAGADA', 13.65),
    ('TICK-0005', (SELECT id FROM estacion WHERE codigo = 'EST-002'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-004'),
     (SELECT id FROM cliente WHERE codigo = 'CLI-003'),
     '2026-07-05 11:00:00', 'PENDIENTE_PAGO', 10.35);

INSERT INTO linea_venta
    (venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe)
VALUES
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0004'),
     (SELECT id FROM producto WHERE referencia = 'FR-500'),
     1, 3.000, 3.75, 11.25),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0004'),
     (SELECT id FROM producto WHERE referencia = 'AG-1500'),
     2, 2.000, 1.20, 2.40),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0005'),
     (SELECT id FROM producto WHERE referencia = 'FR-1000'),
     1, 1.000, 6.75, 6.75),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0005'),
     (SELECT id FROM producto WHERE referencia = 'FR-GRANEL'),
     2, 0.500, 7.19, 3.60);

INSERT INTO cobro (venta_id, importe, fecha_hora, medio_pago) VALUES
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0004'),
     13.65, '2026-07-01 09:06:00', 'EFECTIVO'),
    ((SELECT id FROM venta WHERE referencia_ticket = 'TICK-0005'),
     5.00, '2026-07-05 11:01:00', 'EFECTIVO');

-- ============================================================
-- 9. Incidencias de trabajo
-- ============================================================

-- INC-001 queda sin asignar. Marta es responsable de dos incidencias; Ana y
-- Nuria tienen una. EMP-002, EMP-004 y EMP-006 no tienen ninguna.
INSERT INTO incidencia
    (referencia, estacion_id, empleado_responsable_id, descripcion,
     fecha_hora_apertura, estado)
VALUES
    ('INC-001', (SELECT id FROM estacion WHERE codigo = 'EST-001'), NULL,
     'El surtidor 2 no dispensa', '2026-06-18 08:30:00', 'ABIERTA'),
    ('INC-002', (SELECT id FROM estacion WHERE codigo = 'EST-001'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-001'),
     'Luz parpadeante en la tienda', '2026-06-18 09:00:00', 'EN_CURSO'),
    ('INC-003', (SELECT id FROM estacion WHERE codigo = 'EST-002'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-003'),
     'Falta de cambio en caja', '2026-06-19 10:00:00', 'EN_CURSO'),
    ('INC-004', (SELECT id FROM estacion WHERE codigo = 'EST-002'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-003'),
     'Puerta trasera atascada', '2026-06-20 11:00:00', 'RESUELTA'),
    ('INC-005', (SELECT id FROM estacion WHERE codigo = 'EST-003'),
     (SELECT id FROM empleado WHERE codigo = 'EMP-005'),
     'Fuga en el surtidor 1', '2026-07-02 07:45:00', 'RESUELTA');

SELECT 'Datos de ejemplo cargados correctamente.' AS resultado;
