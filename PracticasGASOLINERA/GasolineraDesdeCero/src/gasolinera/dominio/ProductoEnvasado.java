package gasolinera.dominio;

import java.math.BigDecimal;

/** Producto vendido por unidades completas. */
public final class ProductoEnvasado extends Producto {

    private String formatoEnvase;

    public ProductoEnvasado(int id, String referencia, String descripcion,
                            BigDecimal precioVenta, EstadoProducto estado, String formatoEnvase) {
        super(id, referencia, descripcion, precioVenta, estado);
        setFormatoEnvase(formatoEnvase);
    }

    @Override
    public ModalidadProducto getModalidad() {
        return ModalidadProducto.ENVASADO;
    }

    /** Se aceptan valores enteros aunque tengan ceros decimales, como 2.0. */
    @Override
    protected void validarCantidad(BigDecimal cantidad) {
        Validaciones.cantidadPositiva(cantidad, "La cantidad");
        if (cantidad.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("La cantidad debe ser un número entero de unidades.");
        }
    }

    public String getFormatoEnvase() {
        return formatoEnvase;
    }

    public void setFormatoEnvase(String formatoEnvase) {
        this.formatoEnvase = Validaciones.textoObligatorio(formatoEnvase, "El formato del envase");
    }
}
