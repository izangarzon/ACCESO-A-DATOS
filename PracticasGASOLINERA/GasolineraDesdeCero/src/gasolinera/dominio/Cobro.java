package gasolinera.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Cobro de una venta de tienda. Es información nueva: no sustituye ni transforma
 * los pagos antiguos de combustible de la clase Pago del paquete por defecto.
 */
public class Cobro {

    private final int id;
    private final Venta venta;
    private final BigDecimal importe;
    private final LocalDateTime fechaHora;
    private final MedioPago medioPago;

    public Cobro(int id, Venta venta, BigDecimal importe,
                 LocalDateTime fechaHora, MedioPago medioPago) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.venta = Objects.requireNonNull(venta, "La venta no puede ser null.");
        Validaciones.cantidadPositiva(importe, "El importe del cobro");
        this.importe = importe;
        this.fechaHora = Objects.requireNonNull(fechaHora, "La fecha y hora no pueden ser null.");
        this.medioPago = Objects.requireNonNull(medioPago, "El medio de pago no puede ser null.");
    }

    public String getResumen() {
        return medioPago + " | " + importe + " € | " + fechaHora;
    }

    public int getId() {
        return id;
    }

    public Venta getVenta() {
        return venta;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public MedioPago getMedioPago() {
        return medioPago;
    }
}
