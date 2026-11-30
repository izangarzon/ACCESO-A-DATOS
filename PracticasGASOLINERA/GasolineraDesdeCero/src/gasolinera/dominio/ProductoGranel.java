package gasolinera.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Producto vendido por kilogramos, con una precisión de pesada fija. */
public final class ProductoGranel extends Producto {

    private int precisionPesada;

    public ProductoGranel(int id, String referencia, String descripcion,
                          BigDecimal precioVenta, EstadoProducto estado, int precisionPesada) {
        super(id, referencia, descripcion, precioVenta, estado);
        setPrecisionPesada(precisionPesada);
    }

    @Override
    public ModalidadProducto getModalidad() {
        return ModalidadProducto.GRANEL;
    }

    /** UNNECESSARY falla si la cantidad tiene más decimales de los admitidos. */
    @Override
    protected void validarCantidad(BigDecimal cantidad) {
        Validaciones.cantidadPositiva(cantidad, "La cantidad");
        try {
            cantidad.setScale(precisionPesada, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "La cantidad supera la precisión de pesada admitida (" + precisionPesada + " decimales).");
        }
    }

    public int getPrecisionPesada() {
        return precisionPesada;
    }

    public void setPrecisionPesada(int precisionPesada) {
        Validaciones.enteroPositivo(precisionPesada, "La precisión de pesada");
        if (precisionPesada > 3) {
            throw new IllegalArgumentException("La precisión de pesada máxima es 3 decimales.");
        }
        this.precisionPesada = precisionPesada;
    }
}
