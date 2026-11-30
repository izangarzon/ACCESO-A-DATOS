package gasolinera.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/** Línea de ticket: valida la cantidad y calcula el importe delegando en el producto. */
public class LineaTicket {

    private final Producto producto;
    private final BigDecimal cantidad;
    private final BigDecimal importe;

    public LineaTicket(Producto producto, BigDecimal cantidad) {
        this.producto = Objects.requireNonNull(producto, "El producto no puede ser null.");
        this.importe = producto.calcularImporte(cantidad);
        this.cantidad = cantidad;
    }

    public String getResumen() {
        return producto.getReferencia() + " | " + producto.getModalidad().getNombre()
                + " | " + cantidad + " x " + producto.getPrecioVenta()
                + " = " + importe + " €";
    }

    public Producto getProducto() {
        return producto;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public BigDecimal getImporte() {
        return importe;
    }
}
