package gasolinera.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Devolución de una línea concreta de una venta ya pagada. No borra ni modifica
 * la línea original y guarda su propio reintegro, separado de los cobros.
 */
public class Devolucion {

    private final int id;
    private final LineaVenta linea;
    private final Empleado empleado;
    private final BigDecimal cantidad;
    private final String motivo;
    private final LocalDateTime fechaHora;
    private final BigDecimal importeReintegrado;
    private final boolean aptaParaVenta;

    public Devolucion(int id, LineaVenta linea, Empleado empleado, BigDecimal cantidad,
                      String motivo, LocalDateTime fechaHora, boolean aptaParaVenta) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.linea = Objects.requireNonNull(linea, "La línea de venta no puede ser null.");
        this.empleado = Objects.requireNonNull(empleado, "El empleado no puede ser null.");
        if (linea.getVenta().getEstado() != EstadoVenta.PAGADA) {
            throw new IllegalStateException("Solo se pueden devolver líneas de una venta pagada.");
        }
        this.motivo = Validaciones.textoObligatorio(motivo, "El motivo");
        this.fechaHora = Objects.requireNonNull(fechaHora, "La fecha y hora no pueden ser null.");
        this.aptaParaVenta = aptaParaVenta;
        this.cantidad = cantidad;
        // La línea valida la modalidad, la cantidad acumulada y el tope del reintegro.
        this.importeReintegrado = linea.calcularReintegro(cantidad);
        linea.registrarDevolucion(this);
    }

    public String getResumen() {
        return linea.getProducto().getReferencia() + " | " + cantidad + " | motivo: " + motivo
                + " | reintegro: " + importeReintegrado
                + " | apta para vender: " + aptaParaVenta;
    }

    public int getId() {
        return id;
    }

    public LineaVenta getLinea() {
        return linea;
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public String getMotivo() {
        return motivo;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public BigDecimal getImporteReintegrado() {
        return importeReintegrado;
    }

    public boolean isAptaParaVenta() {
        return aptaParaVenta;
    }
}
