package gasolinera.dominio;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Línea de una venta ya cerrada a efectos de precio: guarda lo que se cobró,
 * aunque después cambie el precio del catálogo.
 */
public class LineaVenta {

    private final int id;
    private final Venta venta;
    private final Producto producto;
    private final int numeroOrden;
    private final BigDecimal cantidad;
    private final BigDecimal precioUnitario;
    private final BigDecimal importe;
    private final List<Devolucion> devoluciones;

    public LineaVenta(int id, Venta venta, Producto producto, int numeroOrden,
                      BigDecimal cantidad, BigDecimal precioUnitario) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.venta = Objects.requireNonNull(venta, "La venta no puede ser null.");
        this.producto = Objects.requireNonNull(producto, "El producto no puede ser null.");
        this.numeroOrden = Validaciones.enteroPositivo(numeroOrden, "El número de orden");
        producto.validarCantidad(cantidad);
        this.cantidad = cantidad;
        Validaciones.cantidadPositiva(precioUnitario, "El precio unitario");
        this.precioUnitario = precioUnitario;
        this.importe = Validaciones.redondearImporte(cantidad.multiply(precioUnitario));
        this.devoluciones = new ArrayList<>();
    }

    public BigDecimal cantidadDevuelta() {
        BigDecimal total = BigDecimal.ZERO;
        for (Devolucion devolucion : devoluciones) {
            total = total.add(devolucion.getCantidad());
        }
        return total;
    }

    public BigDecimal importeReintegrado() {
        BigDecimal total = BigDecimal.ZERO;
        for (Devolucion devolucion : devoluciones) {
            total = total.add(devolucion.getImporteReintegrado());
        }
        return total;
    }

    /** Lanza si la cantidad no es válida; devuelve false si se superaría la comprada. */
    public boolean puedeDevolver(BigDecimal cantidad) {
        Validaciones.cantidadPositiva(cantidad, "La cantidad a devolver");
        producto.validarCantidad(cantidad);
        return cantidadDevuelta().add(cantidad).compareTo(this.cantidad) <= 0;
    }

    /**
     * Reintegro proporcional con el precio cobrado en la venta. Nunca supera el
     * importe que queda por devolver de la línea, aunque el redondeo lo incrementara.
     */
    public BigDecimal calcularReintegro(BigDecimal cantidad) {
        if (!puedeDevolver(cantidad)) {
            throw new IllegalArgumentException("No se puede devolver más de lo comprado.");
        }
        BigDecimal proporcional = Validaciones.redondearImporte(cantidad.multiply(precioUnitario));
        BigDecimal pendiente = importe.subtract(importeReintegrado());
        return proporcional.min(pendiente);
    }

    /** La llama Devolucion cuando ya ha validado cantidad e importe. */
    void registrarDevolucion(Devolucion devolucion) {
        devoluciones.add(Objects.requireNonNull(devolucion, "La devolución no puede ser null."));
    }

    public List<Devolucion> getDevoluciones() {
        return Collections.unmodifiableList(devoluciones);
    }

    public String getResumen() {
        return numeroOrden + ". " + producto.getReferencia() + " | " + cantidad
                + " x " + precioUnitario + " = " + importe;
    }

    public int getId() {
        return id;
    }

    public Venta getVenta() {
        return venta;
    }

    public Producto getProducto() {
        return producto;
    }

    public int getNumeroOrden() {
        return numeroOrden;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public BigDecimal getImporte() {
        return importe;
    }
}
