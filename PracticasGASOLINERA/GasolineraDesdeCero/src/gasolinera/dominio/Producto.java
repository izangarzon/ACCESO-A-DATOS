package gasolinera.dominio;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Producto del catálogo. Cada subclase define cómo se vende y valida su cantidad. */
public abstract class Producto {

    private final int id;
    private final String referencia;
    private String descripcion;
    private BigDecimal precioVenta;
    private EstadoProducto estado;
    private final List<AcuerdoSuministro> acuerdos;

    protected Producto(int id, String referencia, String descripcion,
                       BigDecimal precioVenta, EstadoProducto estado) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.referencia = Validaciones.textoObligatorio(referencia, "La referencia");
        setDescripcion(descripcion);
        setPrecioVenta(precioVenta);
        this.estado = Objects.requireNonNull(estado, "El estado no puede ser null.");
        this.acuerdos = new ArrayList<>();
    }

    public abstract ModalidadProducto getModalidad();

    /**
     * Cada modalidad tiene su propia regla de cantidad. Es pública para que ventas,
     * devoluciones y líneas de ticket validen siempre con la misma regla.
     */
    public abstract void validarCantidad(BigDecimal cantidad);

    /**
     * La línea de ticket usa siempre este método: no necesita condicionales por
     * modalidad, porque la validación la hace cada producto y el importe se calcula igual.
     */
    public final BigDecimal calcularImporte(BigDecimal cantidad) {
        validarCantidad(cantidad);
        return Validaciones.redondearImporte(cantidad.multiply(precioVenta));
    }

    public void retirar() {
        estado = EstadoProducto.RETIRADO;
    }

    public void reactivar() {
        estado = EstadoProducto.ACTIVO;
    }

    /**
     * Todo producto del catálogo debe tener al menos un acuerdo, incluso si está
     * retirado: se conserva el último como referencia para las operaciones antiguas.
     */
    public boolean estaCompleto() {
        return !acuerdos.isEmpty();
    }

    /** Vista de solo lectura: la lista solo la cambia AcuerdoSuministro. */
    public List<AcuerdoSuministro> getAcuerdos() {
        return Collections.unmodifiableList(acuerdos);
    }

    /** La llama AcuerdoSuministro al construirse para mantener la relación en ambos lados. */
    void registrarAcuerdo(AcuerdoSuministro acuerdo) {
        acuerdos.add(Objects.requireNonNull(acuerdo, "El acuerdo no puede ser null."));
    }

    boolean puedeEliminarAcuerdo(AcuerdoSuministro acuerdo) {
        return acuerdos.contains(acuerdo) && acuerdos.size() > 1;
    }

    /** La llama AcuerdoSuministro.eliminar() cuando ya se ha comprobado que queda otro. */
    void quitarAcuerdo(AcuerdoSuministro acuerdo) {
        acuerdos.remove(acuerdo);
    }

    public int getId() {
        return id;
    }

    public String getReferencia() {
        return referencia;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = Validaciones.textoObligatorio(descripcion, "La descripción");
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public void setPrecioVenta(BigDecimal precioVenta) {
        Objects.requireNonNull(precioVenta, "El precio de venta no puede ser null.");
        if (precioVenta.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio de venta debe ser mayor que cero.");
        }
        this.precioVenta = precioVenta;
    }

    public EstadoProducto getEstado() {
        return estado;
    }

    public void setEstado(EstadoProducto estado) {
        this.estado = Objects.requireNonNull(estado, "El estado no puede ser null.");
    }
}
