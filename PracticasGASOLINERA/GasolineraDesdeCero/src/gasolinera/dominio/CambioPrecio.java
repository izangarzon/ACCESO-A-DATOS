package gasolinera.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entrada del historial de precios de un producto. La escribe el trigger de
 * MySQL, no la aplicación. Es de solo lectura: no tiene setters ni métodos
 * para modificarla o borrarla.
 */
public class CambioPrecio {

    private final int id;
    private final Producto producto;
    private final BigDecimal precioAnterior;
    private final BigDecimal precioNuevo;
    private final LocalDateTime fechaHora;

    public CambioPrecio(int id, Producto producto, BigDecimal precioAnterior,
                        BigDecimal precioNuevo, LocalDateTime fechaHora) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.producto = Objects.requireNonNull(producto, "El producto no puede ser null.");
        Validaciones.cantidadPositiva(precioAnterior, "El precio anterior");
        Validaciones.cantidadPositiva(precioNuevo, "El precio nuevo");
        if (precioAnterior.compareTo(precioNuevo) == 0) {
            throw new IllegalArgumentException(
                    "El precio anterior y el nuevo deben ser distintos: no hubo cambio.");
        }
        this.precioAnterior = precioAnterior;
        this.precioNuevo = precioNuevo;
        this.fechaHora = Objects.requireNonNull(fechaHora, "La fecha y hora no pueden ser null.");
    }

    public String getResumen() {
        return producto.getReferencia() + ": " + precioAnterior + " -> " + precioNuevo
                + " el " + fechaHora;
    }

    public int getId() {
        return id;
    }

    public Producto getProducto() {
        return producto;
    }

    public BigDecimal getPrecioAnterior() {
        return precioAnterior;
    }

    public BigDecimal getPrecioNuevo() {
        return precioNuevo;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }
}
