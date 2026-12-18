package gasolinera.servicios;

import gasolinera.dominio.Producto;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.DevolucionDAO;
import gasolinera.persistencia.EmpleadoDAO;
import gasolinera.persistencia.LineaVentaDAO;
import gasolinera.persistencia.ProductoDAO;
import gasolinera.persistencia.VentaDAO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Servicio de devoluciones de tienda (HU-54 a HU-60).
 *
 * Reglas aplicadas:
 * - Solo se devuelven líneas de ventas PAGADAS; la línea original no se toca.
 * - Se suman las devoluciones anteriores para no superar la cantidad comprada.
 * - El reintegro sale del PRECIO COBRADO en la línea, no del catálogo actual.
 * - La mercancía se marca como apta (o no) para volver a vender.
 *
 * Concurrencia (HU-57): la primera sentencia de la transacción bloquea la línea
 * con SELECT ... FOR UPDATE. Otra terminal que intente devolver la misma línea
 * espera a que la primera termine (commit/rollback) y entonces vuelve a contar
 * las unidades pendientes. Por eso las dos devoluciones no pueden sumar más de
 * lo comprado. Siempre se hace rollback si falla algo.
 */
public class ServicioDevoluciones {

    private final DevolucionDAO devolucionDAO;
    private final LineaVentaDAO lineaDAO;
    private final VentaDAO ventaDAO;
    private final ProductoDAO productoDAO;
    private final EmpleadoDAO empleadoDAO;

    public ServicioDevoluciones() {
        this.devolucionDAO = new DevolucionDAO();
        this.lineaDAO = new LineaVentaDAO();
        this.ventaDAO = new VentaDAO();
        this.productoDAO = new ProductoDAO();
        this.empleadoDAO = new EmpleadoDAO();
    }

    /**
     * Registra una devolución y devuelve el id generado por MySQL.
     *
     * Orden importante: bloquear la línea ANTES de leer estado, producto y sumas.
     * Así las lecturas posteriores ven los cambios ya confirmados por otra
     * terminal que estuviera devolviendo la misma línea.
     */
    public int registrarDevolucion(int lineaVentaId, int empleadoId, BigDecimal cantidad,
                                   String motivo, LocalDateTime fechaHora,
                                   boolean aptaVenta) throws SQLException {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad a devolver debe ser mayor que cero.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de la devolución es obligatorio.");
        }
        if (fechaHora == null) {
            throw new IllegalArgumentException("La fecha y hora de la devolución son obligatorias.");
        }
        String textoMotivo = motivo.trim();

        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);
            try {
                // 1) Bloqueo de la línea: hace esperar a otras terminales (HU-57).
                lineaDAO.bloquearPorId(conexion, lineaVentaId);

                // 2) Leemos la línea ya bloqueada.
                Object[] datosLinea = lineaDAO.buscarDatosLinea(conexion, lineaVentaId);
                if (datosLinea == null) {
                    throw new IllegalArgumentException("No existe una línea de venta con ese id.");
                }
                int ventaId = ((Number) datosLinea[0]).intValue();
                int productoId = ((Number) datosLinea[1]).intValue();
                BigDecimal cantidadComprada = (BigDecimal) datosLinea[3];
                BigDecimal precioCobrado = (BigDecimal) datosLinea[4];
                BigDecimal importeLinea = (BigDecimal) datosLinea[5];

                // 3) Solo se devuelve una venta pagada (HU-54).
                String estado = ventaDAO.buscarEstado(conexion, ventaId);
                if (!"PAGADA".equals(estado)) {
                    throw new IllegalStateException("Solo se pueden devolver líneas de una venta pagada.");
                }

                // 4) Empleado y producto existen; el producto valida la modalidad (HU-60 y HU-72).
                if (empleadoDAO.buscarPorId(conexion, empleadoId) == null) {
                    throw new IllegalArgumentException("No existe un empleado con ese id.");
                }
                Producto producto = productoDAO.buscarPorId(conexion, productoId);
                if (producto == null) {
                    throw new IllegalArgumentException("No existe el producto de esa línea.");
                }
                producto.validarCantidad(cantidad);

                // 5) Cantidad y dinero ya devueltos por otras devoluciones (HU-55).
                BigDecimal yaDevuelta = devolucionDAO.sumarCantidadPorLinea(conexion, lineaVentaId);
                BigDecimal pendiente = cantidadComprada.subtract(yaDevuelta);
                if (cantidad.compareTo(pendiente) > 0) {
                    throw new IllegalArgumentException("Solo quedan " + pendiente
                            + " unidades pendientes de devolver en esa línea.");
                }

                // 6) Reintegro con el precio cobrado, nunca con el vigente (HU-56).
                //    setScale(HALF_UP) equivale a Validaciones.redondearImporte(...),
                //    que es package-private y no se puede llamar desde este paquete.
                BigDecimal proporcional = cantidad.multiply(precioCobrado)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal yaReintegrado = devolucionDAO.sumarImportePorLinea(conexion, lineaVentaId);
                BigDecimal pendienteDinero = importeLinea.subtract(yaReintegrado);
                BigDecimal reintegro = proporcional.min(pendienteDinero);

                int id = devolucionDAO.insertar(conexion, lineaVentaId, empleadoId, cantidad,
                        textoMotivo, fechaHora, reintegro, aptaVenta);

                conexion.commit();
                return id;
            } catch (Exception e) {
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /** Líneas disponibles para elegir en el menú. */
    public List<String> lineasParaMenu() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return lineaDAO.listarTodas(conexion);
        }
    }

    /** HU-59: devoluciones de un ticket. */
    public List<String> consultarPorTicket(int ventaId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return devolucionDAO.listarPorTicket(conexion, ventaId);
        }
    }

    /** HU-59: devoluciones de una línea concreta. */
    public List<String> consultarPorLinea(int lineaVentaId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return devolucionDAO.listarPorLinea(conexion, lineaVentaId);
        }
    }

    /** Todas las devoluciones registradas. */
    public List<String> listarTodas() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return devolucionDAO.listarTodas(conexion);
        }
    }
}
