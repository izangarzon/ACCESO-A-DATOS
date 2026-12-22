-- Esquema relacional de la gasolinera.
-- Apartado: "Las estaciones y su puesta en servicio".
-- Requiere MySQL 8.0.16 o posterior para que se apliquen las restricciones CHECK.
-- Todas las tablas usan InnoDB y una clave primaria formada por un único entero autoincremental.
--
-- IMPORTANTE (base de pruebas):
-- Este script borra y vuelve a crear la base de datos "gasolinera_mysql" para
-- dejarla en estado inicial. Úsalo solo en la BD de pruebas, nunca en una BD real.
-- Así se cumple "volver a su estado inicial" ejecutando de nuevo los scripts.

DROP DATABASE IF EXISTS gasolinera_mysql;
CREATE DATABASE gasolinera_mysql
    CHARACTER SET utf8mb4;

USE gasolinera_mysql;

-- Estaciones de servicio.
-- codigo es la referencia de negocio única; id es la clave técnica.
CREATE TABLE estacion (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL COMMENT 'Código interno único en la empresa.',
    nombre VARCHAR(100) NOT NULL COMMENT 'Nombre comercial.',
    direccion VARCHAR(200) NOT NULL,
    telefono VARCHAR(20) NOT NULL,
    fecha_apertura DATE NOT NULL,
    CONSTRAINT pk_estacion PRIMARY KEY (id),
    CONSTRAINT uq_estacion_codigo UNIQUE (codigo)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Estaciones de servicio.';

-- Configuración de emisión de tickets de cada estación (relación 1:1).
-- UNIQUE(estacion_id) impide que una ficha se comparta entre estaciones.
-- No incluye datos fiscales de la empresa: el enunciado los considera comunes a varias estaciones.
CREATE TABLE configuracion_facturacion (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL COMMENT 'Código único que usa soporte para identificar la ficha.',
    estacion_id INT NOT NULL,
    serie_tickets VARCHAR(20) NOT NULL,
    siguiente_numero INT NOT NULL DEFAULT 1 COMMENT 'Primer número que debe utilizar la estación.',
    texto_pie VARCHAR(255) NOT NULL COMMENT 'Texto al pie de los justificantes.',
    CONSTRAINT pk_configuracion_facturacion PRIMARY KEY (id),
    CONSTRAINT uq_configuracion_facturacion_codigo UNIQUE (codigo),
    CONSTRAINT uq_configuracion_facturacion_estacion UNIQUE (estacion_id),
    CONSTRAINT ck_configuracion_siguiente_numero CHECK (siguiente_numero > 0),
    CONSTRAINT fk_configuracion_facturacion_estacion FOREIGN KEY (estacion_id)
        REFERENCES estacion (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Ficha de configuración de facturación, una por estación.';

-- Surtidores: siempre pertenecen a una estación, incluso si están averiados.
-- codigo_equipo es único en la empresa; numero_visible solo es único dentro de la estación.
CREATE TABLE surtidor (
    id INT NOT NULL AUTO_INCREMENT,
    estacion_id INT NOT NULL,
    codigo_equipo VARCHAR(20) NOT NULL COMMENT 'Código de equipo único en toda la empresa.',
    numero_visible INT NOT NULL COMMENT 'Número visible dentro de la estación.',
    tipo_combustible VARCHAR(20) NOT NULL,
    estado_servicio VARCHAR(20) NOT NULL DEFAULT 'OPERATIVO',
    CONSTRAINT pk_surtidor PRIMARY KEY (id),
    CONSTRAINT uq_surtidor_codigo_equipo UNIQUE (codigo_equipo),
    CONSTRAINT uq_surtidor_estacion_numero UNIQUE (estacion_id, numero_visible),
    CONSTRAINT ck_surtidor_numero_visible CHECK (numero_visible > 0),
    CONSTRAINT ck_surtidor_tipo_combustible CHECK (tipo_combustible IN ('GASOLINA_95', 'GASOLINA_98', 'DIESEL')),
    CONSTRAINT ck_surtidor_estado_servicio CHECK (estado_servicio IN ('OPERATIVO', 'AVERIADO', 'MANTENIMIENTO')),
    CONSTRAINT fk_surtidor_estacion FOREIGN KEY (estacion_id)
        REFERENCES estacion (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Surtidores, siempre adscritos a una estación.';

-- Empleados. La estación y el supervisor son la situación actual, no un histórico.
-- El CHECK exige al menos un medio de contacto: teléfono o email.
CREATE TABLE empleado (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL COMMENT 'Número interno único en la empresa.',
    dni VARCHAR(20) NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    telefono VARCHAR(20) NULL,
    email VARCHAR(150) NULL,
    fecha_incorporacion DATE NOT NULL,
    estacion_id INT NOT NULL,
    supervisor_id INT NULL,
    CONSTRAINT pk_empleado PRIMARY KEY (id),
    CONSTRAINT uq_empleado_codigo UNIQUE (codigo),
    CONSTRAINT uq_empleado_dni UNIQUE (dni),
    CONSTRAINT ck_empleado_contacto CHECK (telefono IS NOT NULL OR email IS NOT NULL),
    CONSTRAINT ck_empleado_no_se_supervisa CHECK (supervisor_id IS NULL OR supervisor_id <> id),
    CONSTRAINT fk_empleado_estacion FOREIGN KEY (estacion_id)
        REFERENCES estacion (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_empleado_supervisor FOREIGN KEY (supervisor_id)
        REFERENCES empleado (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Personal con adscripción y supervisor actuales.';

-- Catálogo de funciones. tipo indica qué tabla de condiciones corresponde a cada asignación.
CREATE TABLE funcion (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    descripcion VARCHAR(255) NULL,
    tipo VARCHAR(25) NOT NULL,
    CONSTRAINT pk_funcion PRIMARY KEY (id),
    CONSTRAINT uq_funcion_codigo UNIQUE (codigo),
    CONSTRAINT uq_funcion_nombre UNIQUE (nombre),
    CONSTRAINT ck_funcion_tipo CHECK (tipo IN ('CAJERO', 'EXPENDEDOR', 'RESPONSABLE_TIENDA', 'JEFE_ESTACION'))
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Catálogo de funciones laborales.';

-- Historial de periodos de una función. No guarda estación ni supervisor:
-- la estación es un dato del empleado y el supervisor es una relación distinta.
CREATE TABLE asignacion_funcion (
    id INT NOT NULL AUTO_INCREMENT,
    empleado_id INT NOT NULL,
    funcion_id INT NOT NULL,
    desde DATETIME NOT NULL,
    hasta DATETIME NULL COMMENT 'NULL mientras el periodo sigue vigente.',
    CONSTRAINT pk_asignacion_funcion PRIMARY KEY (id),
    CONSTRAINT ck_asignacion_funcion_fechas CHECK (hasta IS NULL OR hasta > desde),
    CONSTRAINT fk_asignacion_funcion_empleado FOREIGN KEY (empleado_id)
        REFERENCES empleado (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_asignacion_funcion_funcion FOREIGN KEY (funcion_id)
        REFERENCES funcion (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Periodos en los que un empleado desempeña una función.';

-- Condiciones específicas de cada tipo de función, una fila por periodo.
CREATE TABLE condicion_cajero (
    id INT NOT NULL AUTO_INCREMENT,
    asignacion_id INT NOT NULL,
    limite_devoluciones DECIMAL(12,2) NOT NULL,
    CONSTRAINT pk_condicion_cajero PRIMARY KEY (id),
    CONSTRAINT uq_condicion_cajero_asignacion UNIQUE (asignacion_id),
    CONSTRAINT ck_condicion_cajero_limite CHECK (limite_devoluciones > 0),
    CONSTRAINT fk_condicion_cajero_asignacion FOREIGN KEY (asignacion_id)
        REFERENCES asignacion_funcion (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Límite autorizado de devoluciones en un periodo de cajero.';

CREATE TABLE condicion_expendedor (
    id INT NOT NULL AUTO_INCREMENT,
    asignacion_id INT NOT NULL,
    numero_acreditacion VARCHAR(30) NOT NULL,
    caducidad_acreditacion DATE NOT NULL,
    CONSTRAINT pk_condicion_expendedor PRIMARY KEY (id),
    CONSTRAINT uq_condicion_expendedor_asignacion UNIQUE (asignacion_id),
    CONSTRAINT fk_condicion_expendedor_asignacion FOREIGN KEY (asignacion_id)
        REFERENCES asignacion_funcion (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Acreditación para manipular combustibles de un periodo de expendedor.';

CREATE TABLE condicion_responsable_tienda (
    id INT NOT NULL AUTO_INCREMENT,
    asignacion_id INT NOT NULL,
    presupuesto_compras DECIMAL(12,2) NOT NULL,
    CONSTRAINT pk_condicion_responsable_tienda PRIMARY KEY (id),
    CONSTRAINT uq_condicion_responsable_tienda_asignacion UNIQUE (asignacion_id),
    CONSTRAINT ck_condicion_responsable_presupuesto CHECK (presupuesto_compras >= 0),
    CONSTRAINT fk_condicion_responsable_tienda_asignacion FOREIGN KEY (asignacion_id)
        REFERENCES asignacion_funcion (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Presupuesto autorizado de compras en un periodo de responsable de tienda.';

CREATE TABLE condicion_jefe_estacion (
    id INT NOT NULL AUTO_INCREMENT,
    asignacion_id INT NOT NULL,
    nivel_autorizacion INT NOT NULL,
    CONSTRAINT pk_condicion_jefe_estacion PRIMARY KEY (id),
    CONSTRAINT uq_condicion_jefe_asignacion UNIQUE (asignacion_id),
    CONSTRAINT ck_condicion_jefe_nivel CHECK (nivel_autorizacion > 0),
    CONSTRAINT fk_condicion_jefe_asignacion FOREIGN KEY (asignacion_id)
        REFERENCES asignacion_funcion (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Nivel para operaciones excepcionales en un periodo de jefe de estación.';

-- Clientes registrados. Las personas que compran sin registrarse no crean fila aquí;
-- el futuro ticket tendrá cliente_id nullable para representar esas ventas.
-- Criterio de contacto: al menos uno de los dos medios (teléfono o email).
-- Ninguno es obligatorio por separado, pero no se permite que falten los dos:
-- así se puede localizar al cliente sin exigirle un dato que quizá no tiene.
CREATE TABLE cliente (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL COMMENT 'Referencia de negocio única del cliente.',
    nombre VARCHAR(100) NOT NULL,
    telefono VARCHAR(20) NULL,
    email VARCHAR(150) NULL,
    matricula VARCHAR(20) NULL COMMENT 'Matrícula opcional, heredada de la aplicación CSV/JSON.',
    CONSTRAINT pk_cliente PRIMARY KEY (id),
    CONSTRAINT uq_cliente_codigo UNIQUE (codigo),
    CONSTRAINT ck_cliente_contacto CHECK (telefono IS NOT NULL OR email IS NOT NULL)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Clientes registrados; las compras anónimas no se guardan aquí.';

-- Tarjetas de fidelización. Se pueden registrar lotes antes de entregarlos:
-- cliente_id y fecha_asignacion quedan NULL hasta que se asigna un titular.
-- UNIQUE(cliente_id) permite varios NULL en MySQL, pero impide dos tarjetas
-- para un mismo cliente. numero es la referencia de negocio; id es la clave técnica.
CREATE TABLE tarjeta_fidelizacion (
    id INT NOT NULL AUTO_INCREMENT,
    numero VARCHAR(30) NOT NULL COMMENT 'Número único impreso en la tarjeta.',
    fecha_emision DATE NOT NULL COMMENT 'Fecha de registro del lote.',
    cliente_id INT NULL COMMENT 'NULL mientras la tarjeta no se ha entregado.',
    fecha_asignacion DATE NULL COMMENT 'NULL mientras la tarjeta no se ha entregado.',
    CONSTRAINT pk_tarjeta_fidelizacion PRIMARY KEY (id),
    CONSTRAINT uq_tarjeta_numero UNIQUE (numero),
    CONSTRAINT uq_tarjeta_cliente UNIQUE (cliente_id),
    CONSTRAINT ck_tarjeta_estado CHECK (
        (cliente_id IS NULL AND fecha_asignacion IS NULL)
        OR (cliente_id IS NOT NULL AND fecha_asignacion IS NOT NULL
            AND fecha_asignacion >= fecha_emision)
    ),
    CONSTRAINT fk_tarjeta_cliente FOREIGN KEY (cliente_id)
        REFERENCES cliente (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Tarjetas de fidelización, con titular opcional.';

-- Catálogo de productos de la tienda. La modalidad no cambia nunca: una bolsa
-- preparada y una venta a granel del mismo alimento son dos referencias distintas.
-- Los productos retirados no se borran: cambia solo su estado.
-- Referencia comercial = negocio; id = clave técnica.
CREATE TABLE producto (
    id INT NOT NULL AUTO_INCREMENT,
    referencia VARCHAR(50) NOT NULL COMMENT 'Referencia comercial única.',
    descripcion VARCHAR(200) NOT NULL,
    precio_venta DECIMAL(12,2) NOT NULL COMMENT 'Precio vigente por unidad o por kilogramo.',
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    modalidad VARCHAR(20) NOT NULL,
    formato_envase VARCHAR(100) NULL COMMENT 'Solo se informa en productos envasados.',
    precision_pesada INT NULL COMMENT 'Decimales admitidos al pesar; solo en granel.',
    CONSTRAINT pk_producto PRIMARY KEY (id),
    CONSTRAINT uq_producto_referencia UNIQUE (referencia),
    CONSTRAINT ck_producto_precio CHECK (precio_venta > 0),
    CONSTRAINT ck_producto_estado CHECK (estado IN ('ACTIVO', 'RETIRADO')),
    CONSTRAINT ck_producto_modalidad CHECK (modalidad IN ('ENVASADO', 'GRANEL')),
    CONSTRAINT ck_producto_detalle CHECK (
        (modalidad = 'ENVASADO' AND formato_envase IS NOT NULL AND precision_pesada IS NULL)
        OR (modalidad = 'GRANEL' AND precision_pesada IS NOT NULL AND formato_envase IS NULL)
    ),
    CONSTRAINT ck_producto_precision CHECK (precision_pesada IS NULL OR precision_pesada BETWEEN 1 AND 3)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Productos del catálogo, con modalidad fija y estado de comercialización.';

-- Historial automático de cambios de precio. Lo escribe el trigger definido en
-- 02_triggers.sql: la aplicación no inserta, edita ni borra estas filas.
-- Se guardan el precio anterior y el nuevo para reconstruir la evolución.
CREATE TABLE historial_precio (
    id INT NOT NULL AUTO_INCREMENT,
    producto_id INT NOT NULL,
    precio_anterior DECIMAL(12,2) NOT NULL,
    precio_nuevo DECIMAL(12,2) NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_historial_precio PRIMARY KEY (id),
    CONSTRAINT ck_historial_precio_anterior CHECK (precio_anterior > 0),
    CONSTRAINT ck_historial_precio_nuevo CHECK (precio_nuevo > 0),
    CONSTRAINT ck_historial_precio_cambio CHECK (precio_anterior <> precio_nuevo),
    CONSTRAINT fk_historial_precio_producto FOREIGN KEY (producto_id)
        REFERENCES producto (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Cambios de precio registrados automáticamente por un trigger.';

-- Proveedores. Solo se registran los que ya tienen algún acuerdo de suministro;
-- los contactos todavía en negociación quedan fuera del catálogo.
-- Criterio de contacto: al menos teléfono o email, igual que en clientes y empleados.
CREATE TABLE proveedor (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL COMMENT 'Código interno único.',
    identificacion_fiscal VARCHAR(30) NOT NULL,
    razon_social VARCHAR(150) NOT NULL,
    telefono VARCHAR(20) NULL,
    email VARCHAR(150) NULL,
    CONSTRAINT pk_proveedor PRIMARY KEY (id),
    CONSTRAINT uq_proveedor_codigo UNIQUE (codigo),
    CONSTRAINT uq_proveedor_identificacion UNIQUE (identificacion_fiscal),
    CONSTRAINT ck_proveedor_contacto CHECK (telefono IS NOT NULL OR email IS NOT NULL)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Proveedores del catálogo, siempre con al menos un acuerdo.';

-- Acuerdos de suministro. No se guarda historial de condiciones: basta el acuerdo
-- vigente por pareja proveedor-producto. Si el producto se retira, se conserva
-- este acuerdo como última referencia.
CREATE TABLE acuerdo_suministro (
    id INT NOT NULL AUTO_INCREMENT,
    proveedor_id INT NOT NULL,
    producto_id INT NOT NULL,
    referencia_proveedor VARCHAR(50) NOT NULL COMMENT 'Referencia que usa el proveedor.',
    precio_compra DECIMAL(12,2) NOT NULL,
    plazo_entrega_dias INT NOT NULL,
    CONSTRAINT pk_acuerdo_suministro PRIMARY KEY (id),
    CONSTRAINT uq_acuerdo_proveedor_producto UNIQUE (proveedor_id, producto_id),
    CONSTRAINT ck_acuerdo_precio CHECK (precio_compra > 0),
    CONSTRAINT ck_acuerdo_plazo CHECK (plazo_entrega_dias > 0),
    CONSTRAINT fk_acuerdo_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedor (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_acuerdo_producto FOREIGN KEY (producto_id)
        REFERENCES producto (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Acuerdo vigente entre un proveedor y un producto.';

-- Campañas promocionales. Pueden registrarse antes de que se apunte ningún cliente,
-- así que NO se exige al menos un inscrito (a diferencia de los proveedores).
-- Se usa "campania" sin ñ en los identificadores para evitar problemas de codificación.
CREATE TABLE campania (
    id INT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(30) NOT NULL COMMENT 'Código único de campaña.',
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(300) NOT NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    CONSTRAINT pk_campania PRIMARY KEY (id),
    CONSTRAINT uq_campania_codigo UNIQUE (codigo),
    CONSTRAINT ck_campania_fechas CHECK (fecha_fin >= fecha_inicio)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Campañas promocionales, con periodo de validez.';

-- Inscripciones: relación N-M entre clientes registrados y campañas. Se guarda la
-- fecha de cada inscripción y no se repite la misma pareja. No se exige tarjeta.
CREATE TABLE inscripcion_campania (
    id INT NOT NULL AUTO_INCREMENT,
    campania_id INT NOT NULL,
    cliente_id INT NOT NULL,
    fecha_inscripcion DATE NOT NULL,
    CONSTRAINT pk_inscripcion_campania PRIMARY KEY (id),
    CONSTRAINT uq_inscripcion_cliente_campania UNIQUE (campania_id, cliente_id),
    CONSTRAINT fk_inscripcion_campania FOREIGN KEY (campania_id)
        REFERENCES campania (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_inscripcion_cliente FOREIGN KEY (cliente_id)
        REFERENCES cliente (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Inscripción de clientes registrados en campañas promocionales.';

-- Ventas de tienda. Una venta pertenece a una estación y la registra un empleado.
-- cliente_id es NULL en las compras anónimas: no se inventa un cliente genérico.
-- El importe total se copia al registrar para compararlo con los cobros.
CREATE TABLE venta (
    id INT NOT NULL AUTO_INCREMENT,
    referencia_ticket VARCHAR(50) NOT NULL COMMENT 'Referencia única de ticket en la empresa.',
    estacion_id INT NOT NULL,
    empleado_id INT NOT NULL,
    cliente_id INT NULL COMMENT 'NULL = venta anónima.',
    fecha_hora DATETIME NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR',
    importe_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT pk_venta PRIMARY KEY (id),
    CONSTRAINT uq_venta_referencia UNIQUE (referencia_ticket),
    CONSTRAINT ck_venta_estado CHECK (estado IN ('BORRADOR', 'PENDIENTE_PAGO', 'PAGADA')),
    CONSTRAINT ck_venta_importe CHECK (importe_total >= 0),
    CONSTRAINT fk_venta_estacion FOREIGN KEY (estacion_id)
        REFERENCES estacion (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_venta_empleado FOREIGN KEY (empleado_id)
        REFERENCES empleado (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_venta_cliente FOREIGN KEY (cliente_id)
        REFERENCES cliente (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Ventas de tienda, con estado de cobro y cliente opcional.';

-- Líneas de venta. Cada línea guarda el precio realmente cobrado, no el vigente
-- del catálogo, para que los cambios de precio no reescriban tickets antiguos.
CREATE TABLE linea_venta (
    id INT NOT NULL AUTO_INCREMENT,
    venta_id INT NOT NULL,
    producto_id INT NOT NULL,
    numero_orden INT NOT NULL,
    cantidad DECIMAL(12,3) NOT NULL,
    precio_unitario DECIMAL(12,2) NOT NULL,
    importe DECIMAL(12,2) NOT NULL,
    CONSTRAINT pk_linea_venta PRIMARY KEY (id),
    CONSTRAINT uq_linea_venta_orden UNIQUE (venta_id, numero_orden),
    CONSTRAINT ck_linea_venta_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_linea_venta_precio CHECK (precio_unitario > 0),
    CONSTRAINT ck_linea_venta_importe CHECK (importe > 0),
    CONSTRAINT fk_linea_venta_venta FOREIGN KEY (venta_id)
        REFERENCES venta (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_linea_venta_producto FOREIGN KEY (producto_id)
        REFERENCES producto (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Líneas de una venta, con precio e importe cobrados.';

-- Cobros de tienda. NO sustituye a los pagos antiguos de combustible de Pago/CSV/JSON:
-- es información nueva, separada, con medio de pago y fecha y hora completas.
CREATE TABLE cobro (
    id INT NOT NULL AUTO_INCREMENT,
    venta_id INT NOT NULL,
    importe DECIMAL(12,2) NOT NULL,
    fecha_hora DATETIME NOT NULL,
    medio_pago VARCHAR(20) NOT NULL,
    CONSTRAINT pk_cobro PRIMARY KEY (id),
    CONSTRAINT ck_cobro_importe CHECK (importe > 0),
    CONSTRAINT ck_cobro_medio CHECK (medio_pago IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA')),
    CONSTRAINT fk_cobro_venta FOREIGN KEY (venta_id)
        REFERENCES venta (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Cobros parciales o totales de una venta de tienda.';

-- Devoluciones sobre una línea concreta de una venta ya pagada. No hay documento
-- agrupador: cada línea devuelta genera su propia fila. El reintegro es independiente
-- de los cobros recibidos y no modifica la línea original.
CREATE TABLE devolucion (
    id INT NOT NULL AUTO_INCREMENT,
    linea_venta_id INT NOT NULL,
    empleado_id INT NOT NULL,
    cantidad DECIMAL(12,3) NOT NULL,
    motivo VARCHAR(200) NOT NULL,
    fecha_hora DATETIME NOT NULL,
    importe_reintegrado DECIMAL(12,2) NOT NULL,
    apta_venta TINYINT(1) NOT NULL DEFAULT 0 COMMENT '¿Se puede volver a vender?',
    CONSTRAINT pk_devolucion PRIMARY KEY (id),
    CONSTRAINT ck_devolucion_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_devolucion_importe CHECK (importe_reintegrado >= 0),
    CONSTRAINT fk_devolucion_linea FOREIGN KEY (linea_venta_id)
        REFERENCES linea_venta (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_devolucion_empleado FOREIGN KEY (empleado_id)
        REFERENCES empleado (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Devoluciones parciales o totales de líneas de venta.';

-- Incidencias de una estación. Solo se guarda el responsable actual, que puede
-- faltar al abrir. No se confunde con el supervisor ni con las funciones del empleado.
CREATE TABLE incidencia (
    id INT NOT NULL AUTO_INCREMENT,
    referencia VARCHAR(50) NOT NULL,
    estacion_id INT NOT NULL,
    empleado_responsable_id INT NULL,
    descripcion VARCHAR(300) NOT NULL,
    fecha_hora_apertura DATETIME NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTA',
    CONSTRAINT pk_incidencia PRIMARY KEY (id),
    CONSTRAINT uq_incidencia_referencia UNIQUE (referencia),
    CONSTRAINT ck_incidencia_estado CHECK (estado IN ('ABIERTA', 'EN_CURSO', 'RESUELTA')),
    CONSTRAINT ck_incidencia_responsable CHECK (
        (estado = 'ABIERTA' AND empleado_responsable_id IS NULL)
        OR (estado IN ('EN_CURSO', 'RESUELTA') AND empleado_responsable_id IS NOT NULL)
    ),
    CONSTRAINT fk_incidencia_estacion FOREIGN KEY (estacion_id)
        REFERENCES estacion (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_incidencia_responsable FOREIGN KEY (empleado_responsable_id)
        REFERENCES empleado (id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4
  COMMENT = 'Incidencias de trabajo con responsable actual opcional.';

-- Reglas que NO quedan garantizadas únicamente por restricciones SQL:
-- 1. Alta conjunta estación + ficha. MySQL no permite que ambas tablas tengan entre sí
--    una FK obligatoria sin caer en referencias circulares imposibles de cargar.
--    La aplicación insertará las dos filas en una sola transacción (fase JDBC).
-- 2. Toda estación debe tener al menos un surtidor y no se puede retirar el último.
--    Se comprobará en la aplicación dentro de la misma transacción. En el modelo Java,
--    Estacion.quitarSurtidor ya impide dejar la estación sin equipos.
-- 3. Periodos solapados de una misma función para un empleado. El CHECK de fechas
--    solo compara cada fila por separado. Empleado.asignarFuncion lo valida en Java
--    y la fase JDBC deberá repetirlo dentro de la transacción.
-- 4. Ciclos de supervisión. El CHECK impide supervisarse a uno mismo, pero no detecta
--    ciclos indirectos. Empleado.setSupervisor recorre la cadena y los rechaza.
-- 5. Cada asignación debe tener la fila de condición de su tipo. No se puede exigir
--    con FK entre varias tablas; la aplicación lo garantizará al dar de alta.
-- 6. Las ventas sin cliente registrado no tendrán fila en cliente. El futuro ticket
--    deberá permitir cliente_id NULL y no inventar un cliente anónimo.
-- 7. La cantidad de cada línea de ticket se valida en Java según la modalidad del
--    producto (enteros para envasados, decimales con la precisión del granel).
--    MySQL no puede comprobar esa regla sin conocer la modalidad de cada fila.
-- 8. Todo proveedor y todo producto debe tener al menos un acuerdo. Una FK no puede
--    exigirlo porque el acuerdo se crea después. En Java, estaCompleto() lo comprueba
--    y eliminar() impide borrar el último acuerdo. La fase JDBC insertará las filas
--    en una sola transacción y confirmará solo cuando ambos estén completos.
-- 9. La fecha de inscripción debe estar entre fecha_inicio y fecha_fin de la campaña.
--    Un CHECK de inscripcion_campania no puede leer las fechas de otra tabla, así que
--    lo valida Java en InscripcionCampania y se repetirá en la fase JDBC.
-- 10. Una venta registrada debe tener al menos una línea y los números de orden no se
--     repiten. La UNIQUE cubre lo segundo; Venta.registrar() comprueba lo primero y
--     la fase JDBC insertará venta y líneas en una sola transacción.
-- 11. Al confirmar el pago, la suma de cobros debe coincidir con el importe total.
--     Lo valida Venta.confirmarPago() y se repetirá dentro de la transacción JDBC.
-- 12. La cantidad total devuelta no puede superar la comprada y el reintegro nunca
--     supera el importe pendiente de la línea. Lo comprueban LineaVenta y Devolucion
--     en Java; las operaciones simultáneas se abordarán en una fase posterior.
-- 13. El responsable de una incidencia debe trabajar en la misma estación. SQL no
--     puede comparar dos FK sin trigger: lo valida Incidencia.asignarResponsable().
