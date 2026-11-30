-- Trigger obligatorio del historial de precios.
-- Ejecutar después de 01_esquema.sql, sobre la base gasolinera_mysql.
-- Requiere MySQL 8.0.16 o posterior.

USE gasolinera_mysql;

DROP TRIGGER IF EXISTS trg_producto_precio_historial;

DELIMITER $$

CREATE TRIGGER trg_producto_precio_historial
AFTER UPDATE ON producto
FOR EACH ROW
BEGIN
    -- Solo se registra un cambio real de precio. Guardar el mismo precio,
    -- cambiar solo la descripción o crear el producto no generan entradas.
    IF NEW.precio_venta <> OLD.precio_venta THEN
        INSERT INTO historial_precio (producto_id, precio_anterior, precio_nuevo, fecha_hora)
        VALUES (OLD.id, OLD.precio_venta, NEW.precio_venta, NOW());
    END IF;
END$$

DELIMITER ;

-- Notas de funcionamiento:
-- 1. Es AFTER UPDATE: cuando se escribe la entrada, el cambio ya se ha aceptado.
-- 2. El INSERT forma parte de la misma transacción InnoDB. Si se modifica el
--    precio dentro de una transacción y después se deshace con ROLLBACK,
--    desaparecen tanto el precio nuevo como su entrada en historial_precio.
-- 3. El trigger vive en la base de datos, así que también se ejecuta si el
--    precio se cambia desde MySQL Workbench u otra herramienta SQL.
-- 4. La aplicación no ofrece operaciones para editar o borrar estas entradas:
--    la clase CambioPrecio es de solo lectura y no tiene setters ni borrado.
-- 5. No se añaden triggers que bloqueen UPDATE/DELETE sobre historial_precio:
--    el enunciado pide que la aplicación no ofrezca esas operaciones, no que
--    la base de datos impida cualquier mantenimiento manual.
