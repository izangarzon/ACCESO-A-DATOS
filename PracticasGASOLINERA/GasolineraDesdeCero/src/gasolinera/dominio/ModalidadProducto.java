package gasolinera.dominio;

/** Forma de venta de un producto. La modalidad no cambia durante su comercialización. */
public enum ModalidadProducto {

    ENVASADO("Envasado"),
    GRANEL("Granel");

    private final String nombre;

    ModalidadProducto(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }
}
