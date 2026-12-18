package gasolinera.servicios;

import gasolinera.dominio.Cliente;
import gasolinera.dominio.EstadoVenta;
import gasolinera.dominio.MedioPago;
import gasolinera.dominio.Producto;
import gasolinera.dominio.Venta;
import gasolinera.persistencia.CobroDAO;
import gasolinera.persistencia.ClienteDAO;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.EmpleadoDAO;
import gasolinera.persistencia.EstacionDAO;
import gasolinera.persistencia.LineaVentaDAO;
import gasolinera.persistencia.ProductoDAO;
import gasolinera.persistencia.VentaDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Servicio de ventas de tienda y cobros (HU-29 y HU-46 a HU-53).
 *
 * Decisiones importantes:
 * - La venta se guarda entera o no se guarda nada (transacción).
 * - El precio de cada línea se copia del catálogo en el momento de vender.
 * - Una venta se marca PAGADA solo cuando la suma de cobros es EXACTAMENTE el total.
 */
public class ServicioVentas {

    private final VentaDAO ventaDAO;
    private final LineaVentaDAO lineaDAO;
    private final CobroDAO cobroDAO;
    private final ProductoDAO productoDAO;
    private final EstacionDAO estacionDAO;
    private final EmpleadoDAO empleadoDAO;
    private final ClienteDAO clienteDAO;

    public ServicioVentas() {
        this.ventaDAO = new VentaDAO();
        this.lineaDAO = new LineaVentaDAO();
        this.cobroDAO = new CobroDAO();
        this.productoDAO = new ProductoDAO();
        this.estacionDAO = new EstacionDAO();
        this.empleadoDAO = new EmpleadoDAO();
        this.clienteDAO = new ClienteDAO();
    }

    /**
     * HU-46, HU-47, HU-48, HU-53 y HU-29: registra una venta con una o más líneas.
     *
     * clienteId a null significa venta anónima: no se inventa un cliente genérico.
     * Las dos listas (productos y cantidades) deben tener el mismo tamaño; el
     * número de orden de cada línea es su posición + 1.
     */
    public Venta registrarVenta(String referenciaTicket, int estacionId, int empleadoId,
                                Integer clienteId, LocalDateTime fechaHora,
                                List<Integer> productoIds, List<BigDecimal> cantidades)
            throws SQLException {
        if (referenciaTicket == null || referenciaTicket.isBlank()) {
            throw new IllegalArgumentException("La referencia del ticket es obligatoria.");
        }
        if (fechaHora == null) {
            throw new IllegalArgumentException("La fecha y hora de la venta son obligatorias.");
        }
        if (productoIds == null || cantidades == null || productoIds.isEmpty()
                || productoIds.size() != cantidades.size()) {
            throw new IllegalArgumentException(
                    "La venta debe tener al menos una línea y cantidades para cada producto.");
        }

        String referencia = referenciaTicket.trim();
        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);
            try {
                if (ventaDAO.existeReferencia(conexion, referencia)) {
                    throw new IllegalArgumentException("Ya existe un ticket con esa referencia.");
                }
                if (estacionDAO.buscarPorId(conexion, estacionId) == null) {
                    throw new IllegalArgumentException("No existe una estación con ese id.");
                }
                if (empleadoDAO.buscarPorId(conexion, empleadoId) == null) {
                    throw new IllegalArgumentException("No existe un empleado con ese id.");
                }
                Cliente cliente = null;
                if (clienteId != null) {
                    cliente = clienteDAO.buscarPorId(conexion, clienteId);
                    if (cliente == null) {
                        throw new IllegalArgumentException("No existe un cliente con ese id.");
                    }
                }

                // Primero la cabecera con total 0 y estado pendiente; se corrige al final.
                int ventaId = ventaDAO.insertar(conexion, referencia, estacionId, empleadoId,
                        clienteId, fechaHora, EstadoVenta.PENDIENTE_PAGO.name(), BigDecimal.ZERO);

                // Este objeto de dominio aplica las reglas: una línea como mínimo,
                // orden no repetido, cantidad válida según modalidad y redondeo HALF_UP.
                Venta venta = new Venta(ventaId, referencia,
                        estacionDAO.buscarPorId(conexion, estacionId),
                        empleadoDAO.buscarPorId(conexion, empleadoId), cliente, fechaHora);

                for (int i = 0; i < productoIds.size(); i++) {
                    Producto producto = productoDAO.buscarPorId(conexion, productoIds.get(i));
                    if (producto == null) {
                        throw new IllegalArgumentException(
                                "No existe un producto con id " + productoIds.get(i) + ".");
                    }
                    BigDecimal cantidad = cantidades.get(i);
                    producto.validarCantidad(cantidad);
                    BigDecimal importe = producto.calcularImporte(cantidad);

                    int numeroOrden = i + 1;
                    int lineaId = lineaDAO.insertar(conexion, ventaId, producto.getId(),
                            numeroOrden, cantidad, producto.getPrecioVenta(), importe);
                    venta.agregarLinea(lineaId, producto, numeroOrden,
                            cantidad, producto.getPrecioVenta());
                }

                venta.registrar(); // calcula el total y deja la venta pendiente de pago
                ventaDAO.actualizarImporteEstado(conexion, ventaId,
                        venta.getImporteTotal(), EstadoVenta.PENDIENTE_PAGO.name());

                conexion.commit();
                return venta;
            } catch (Exception e) {
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /**
     * HU-49 y HU-50: registra un cobro y Actualiza el estado de la venta.
     * Se rechaza si el importe es negativo o si la suma supera el total.
     */
    public int registrarCobro(int ventaId, BigDecimal importe, LocalDateTime fechaHora,
                              MedioPago medioPago) throws SQLException {
        if (importe == null || importe.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El importe del cobro debe ser mayor que cero.");
        }
        if (fechaHora == null) {
            throw new IllegalArgumentException("La fecha y hora del cobro son obligatorias.");
        }
        if (medioPago == null) {
            throw new IllegalArgumentException("El medio de pago es obligatorio.");
        }

        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);
            try {
                Object[] cabecera = ventaDAO.buscarCabecera(conexion, ventaId);
                if (cabecera == null) {
                    throw new IllegalArgumentException("No existe una venta con ese id.");
                }
                String estado = (String) cabecera[5];
                if (EstadoVenta.PAGADA.name().equals(estado)) {
                    throw new IllegalStateException("La venta ya está pagada; no se pueden añadir cobros.");
                }
                BigDecimal total = (BigDecimal) cabecera[6];
                BigDecimal yaCobrado = cobroDAO.sumarPorVenta(conexion, ventaId);
                BigDecimal nuevoTotalCobrado = yaCobrado.add(importe);

                if (nuevoTotalCobrado.compareTo(total) > 0) {
                    throw new IllegalArgumentException("La suma de cobros supera el importe de la venta.");
                }

                int cobroId = cobroDAO.insertar(conexion, ventaId, importe, fechaHora, medioPago);
                if (nuevoTotalCobrado.compareTo(total) == 0) {
                    ventaDAO.actualizarEstado(conexion, ventaId, EstadoVenta.PAGADA.name());
                } else {
                    ventaDAO.actualizarEstado(conexion, ventaId, EstadoVenta.PENDIENTE_PAGO.name());
                }

                conexion.commit();
                return cobroId;
            } catch (Exception e) {
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /** HU-51: ticket completo con cabecera, líneas y cobros. */
    public List<String> consultarTicket(int ventaId) throws SQLException {
        List<String> filas = new ArrayList<String>();
        try (Connection conexion = ConexionMySQL.getConnection()) {
            filas.addAll(ventaDAO.buscarTicket(conexion, ventaId));
            if (filas.isEmpty()) {
                throw new IllegalArgumentException("No existe una venta con ese id.");
            }
            filas.add("Líneas:");
            filas.addAll(lineaDAO.listarPorVenta(conexion, ventaId));
            filas.add("Cobros:");
            List<String> cobros = cobroDAO.listarPorVenta(conexion, ventaId);
            filas.addAll(cobros.isEmpty() ? List.of("  (ninguno)") : cobros);
        }
        return filas;
    }

    /** Listado de tickets con estado de pago. */
    public List<String> listarVentas() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return ventaDAO.listarResumidos(conexion);
        }
    }

    /** Estado de pago con importes (HU-50). */
    public String estadoPago(int ventaId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Object[] cabecera = ventaDAO.buscarCabecera(conexion, ventaId);
            if (cabecera == null) {
                throw new IllegalArgumentException("No existe una venta con ese id.");
            }
            BigDecimal total = (BigDecimal) cabecera[6];
            BigDecimal cobrado = cobroDAO.sumarPorVenta(conexion, ventaId);
            return "Ticket " + cabecera[0] + " | estado " + cabecera[5]
                    + " | total " + total + " € | cobrado " + cobrado + " €"
                    + " | pendiente " + total.subtract(cobrado) + " €";
        }
    }
}
