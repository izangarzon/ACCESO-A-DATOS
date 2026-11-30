package gasolinera.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Venta de tienda: una estación, un empleado y un cliente que puede no existir. */
public class Venta {

    private final int id;
    private final String referenciaTicket;
    private final Estacion estacion;
    private final Empleado empleado;
    private final Cliente cliente;
    private final LocalDateTime fechaHora;
    private EstadoVenta estado;
    private BigDecimal importeTotal;
    private final List<LineaVenta> lineas;
    private final List<Cobro> cobros;

    public Venta(int id, String referenciaTicket, Estacion estacion, Empleado empleado,
                 Cliente cliente, LocalDateTime fechaHora) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.referenciaTicket = Validaciones.textoObligatorio(referenciaTicket, "La referencia de ticket");
        this.estacion = Objects.requireNonNull(estacion, "La estación no puede ser null.");
        this.empleado = Objects.requireNonNull(empleado, "El empleado no puede ser null.");
        this.cliente = cliente;
        this.fechaHora = Objects.requireNonNull(fechaHora, "La fecha y hora no pueden ser null.");
        this.estado = EstadoVenta.BORRADOR;
        this.importeTotal = BigDecimal.ZERO;
        this.lineas = new ArrayList<>();
        this.cobros = new ArrayList<>();
    }

    /** Solo un borrador admite líneas y un mismo número de orden no se repite. */
    public LineaVenta agregarLinea(int id, Producto producto, int numeroOrden,
                                   BigDecimal cantidad, BigDecimal precioUnitario) {
        if (estado != EstadoVenta.BORRADOR) {
            throw new IllegalStateException("Solo se pueden añadir líneas a un borrador.");
        }
        if (tieneLineaConOrden(numeroOrden)) {
            throw new IllegalArgumentException("Ya existe una línea con ese número de orden.");
        }
        LineaVenta linea = new LineaVenta(id, this, producto, numeroOrden, cantidad, precioUnitario);
        lineas.add(linea);
        return linea;
    }

    public boolean tieneLineaConOrden(int numeroOrden) {
        for (LineaVenta linea : lineas) {
            if (linea.getNumeroOrden() == numeroOrden) {
                return true;
            }
        }
        return false;
    }

    /** Un carrito vacío no pasa a ser una venta registrada. */
    public void registrar() {
        if (estado != EstadoVenta.BORRADOR) {
            throw new IllegalStateException("La venta ya está registrada.");
        }
        if (lineas.isEmpty()) {
            throw new IllegalStateException("Una venta registrada debe tener al menos una línea.");
        }
        importeTotal = calcularImporteLineas();
        estado = EstadoVenta.PENDIENTE_PAGO;
    }

    /** Acepta cobros parciales mientras la venta esté pendiente de pago. */
    public Cobro registrarCobro(int id, BigDecimal importe,
                                LocalDateTime fechaHora, MedioPago medioPago) {
        if (estado == EstadoVenta.BORRADOR) {
            throw new IllegalStateException("La venta todavía no está registrada.");
        }
        if (estado == EstadoVenta.PAGADA) {
            throw new IllegalStateException("La venta ya está pagada.");
        }
        Cobro cobro = new Cobro(id, this, importe, fechaHora, medioPago);
        cobros.add(cobro);
        return cobro;
    }

    public BigDecimal totalCobrado() {
        BigDecimal total = BigDecimal.ZERO;
        for (Cobro cobro : cobros) {
            total = total.add(cobro.getImporte());
        }
        return total;
    }

    public BigDecimal getImportePendiente() {
        return importeTotal.subtract(totalCobrado());
    }

    /** La venta solo se marca como pagada cuando la suma de cobros coincide con el total. */
    public void confirmarPago() {
        if (estado == EstadoVenta.BORRADOR) {
            throw new IllegalStateException("La venta todavía no está registrada.");
        }
        if (estado == EstadoVenta.PAGADA) {
            throw new IllegalStateException("La venta ya está pagada.");
        }
        if (totalCobrado().compareTo(importeTotal) != 0) {
            throw new IllegalStateException(
                    "La suma de los cobros debe coincidir con el importe de la venta.");
        }
        estado = EstadoVenta.PAGADA;
    }

    private BigDecimal calcularImporteLineas() {
        BigDecimal total = BigDecimal.ZERO;
        for (LineaVenta linea : lineas) {
            total = total.add(linea.getImporte());
        }
        return total;
    }

    public String getResumen() {
        return referenciaTicket + " | " + estado + " | total: " + importeTotal
                + " | cobrado: " + totalCobrado()
                + " | cliente: " + (cliente == null ? "anónimo" : cliente.getNombre());
    }

    public int getId() {
        return id;
    }

    public String getReferenciaTicket() {
        return referenciaTicket;
    }

    public Estacion getEstacion() {
        return estacion;
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public EstadoVenta getEstado() {
        return estado;
    }

    public BigDecimal getImporteTotal() {
        return importeTotal;
    }

    public List<LineaVenta> getLineas() {
        return Collections.unmodifiableList(lineas);
    }

    public List<Cobro> getCobros() {
        return Collections.unmodifiableList(cobros);
    }
}
