package gasolinera.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Acuerdo vigente por el que un proveedor suministra un producto.
 * No se guarda historial: solo puede existir un acuerdo por pareja proveedor-producto.
 */
public class AcuerdoSuministro {

    private final int id;
    private final Proveedor proveedor;
    private final Producto producto;
    private String referenciaProveedor;
    private BigDecimal precioCompra;
    private int plazoEntregaDias;

    public AcuerdoSuministro(int id, Proveedor proveedor, Producto producto,
                             String referenciaProveedor, BigDecimal precioCompra,
                             int plazoEntregaDias) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.proveedor = Objects.requireNonNull(proveedor, "El proveedor no puede ser null.");
        this.producto = Objects.requireNonNull(producto, "El producto no puede ser null.");
        if (proveedor.tieneAcuerdoCon(producto)) {
            throw new IllegalArgumentException("Ya existe un acuerdo entre el proveedor "
                    + proveedor.getCodigo() + " y el producto " + producto.getReferencia() + ".");
        }
        setReferenciaProveedor(referenciaProveedor);
        setPrecioCompra(precioCompra);
        setPlazoEntregaDias(plazoEntregaDias);
        // Solo se registran las referencias cruzadas si han pasado todas las validaciones.
        proveedor.agregarAcuerdo(this);
        producto.registrarAcuerdo(this);
    }

    /** No se puede dejar a ninguno de los dos sin acuerdos: quedaría aislado. */
    public void eliminar() {
        if (!proveedor.puedeEliminarAcuerdo(this)) {
            throw new IllegalStateException("No se puede eliminar el último acuerdo del proveedor "
                    + proveedor.getCodigo() + ".");
        }
        if (!producto.puedeEliminarAcuerdo(this)) {
            throw new IllegalStateException("No se puede eliminar el último acuerdo del producto "
                    + producto.getReferencia() + ".");
        }
        proveedor.quitarAcuerdo(this);
        producto.quitarAcuerdo(this);
    }

    public String getResumen() {
        return proveedor.getCodigo() + " -> " + producto.getReferencia()
                + " | ref. proveedor: " + referenciaProveedor
                + " | compra: " + precioCompra
                + " | plazo: " + plazoEntregaDias + " días";
    }

    public int getId() {
        return id;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public Producto getProducto() {
        return producto;
    }

    public String getReferenciaProveedor() {
        return referenciaProveedor;
    }

    public void setReferenciaProveedor(String referenciaProveedor) {
        this.referenciaProveedor = Validaciones.textoObligatorio(
                referenciaProveedor, "La referencia del proveedor");
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(BigDecimal precioCompra) {
        Validaciones.cantidadPositiva(precioCompra, "El precio de compra");
        this.precioCompra = precioCompra;
    }

    public int getPlazoEntregaDias() {
        return plazoEntregaDias;
    }

    public void setPlazoEntregaDias(int plazoEntregaDias) {
        this.plazoEntregaDias = Validaciones.enteroPositivo(plazoEntregaDias, "El plazo de entrega");
    }
}
