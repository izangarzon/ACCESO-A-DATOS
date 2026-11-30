package gasolinera.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Proveedor del catálogo. Solo se considera registrado cuando tiene algún acuerdo. */
public class Proveedor {

    private final int id;
    private final String codigo;
    private final String identificacionFiscal;
    private String razonSocial;
    private String telefono;
    private String email;
    private final List<AcuerdoSuministro> acuerdos;

    public Proveedor(int id, String codigo, String identificacionFiscal, String razonSocial,
                     String telefono, String email) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.codigo = Validaciones.textoObligatorio(codigo, "El código del proveedor");
        this.identificacionFiscal = Validaciones.textoObligatorio(
                identificacionFiscal, "La identificación fiscal");
        setRazonSocial(razonSocial);
        setContacto(telefono, email);
        this.acuerdos = new ArrayList<>();
    }

    /*
     * Criterio de contacto de los proveedores: el mismo que ya elegimos para
     * empleados y clientes. Hay que poder localizar al proveedor, pero no se le
     * exige facilitar los dos medios. Lo único que se prohíbe es que falten los dos.
     */
    public final void setContacto(String telefono, String email) {
        String telefonoLimpio = Validaciones.textoOpcional(telefono, "El teléfono");
        String emailLimpio = Validaciones.textoOpcional(email, "El email");
        if (telefonoLimpio == null && emailLimpio == null) {
            throw new IllegalArgumentException("Debe informarse al menos un medio de contacto.");
        }
        this.telefono = telefonoLimpio;
        this.email = emailLimpio;
    }

    /** Un proveedor solo entra en el catálogo si suministra al menos un producto. */
    public boolean estaCompleto() {
        return !acuerdos.isEmpty();
    }

    /** Evita duplicar el acuerdo vigente entre el mismo proveedor y producto. */
    public boolean tieneAcuerdoCon(Producto producto) {
        Objects.requireNonNull(producto, "El producto no puede ser null.");
        for (AcuerdoSuministro acuerdo : acuerdos) {
            if (acuerdo.getProducto().equals(producto)) {
                return true;
            }
        }
        return false;
    }

    /** La llama AcuerdoSuministro al construirse. */
    void agregarAcuerdo(AcuerdoSuministro acuerdo) {
        acuerdos.add(Objects.requireNonNull(acuerdo, "El acuerdo no puede ser null."));
    }

    boolean puedeEliminarAcuerdo(AcuerdoSuministro acuerdo) {
        return acuerdos.contains(acuerdo) && acuerdos.size() > 1;
    }

    /** La llama AcuerdoSuministro.eliminar() cuando ya se ha comprobado que queda otro. */
    void quitarAcuerdo(AcuerdoSuministro acuerdo) {
        acuerdos.remove(acuerdo);
    }

    /** Vista de solo lectura: la lista solo la cambia AcuerdoSuministro. */
    public List<AcuerdoSuministro> getAcuerdos() {
        return Collections.unmodifiableList(acuerdos);
    }

    public String getResumen() {
        return codigo + " - " + razonSocial + " | acuerdos: " + acuerdos.size()
                + " | completo: " + estaCompleto();
    }

    public int getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getIdentificacionFiscal() {
        return identificacionFiscal;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = Validaciones.textoObligatorio(razonSocial, "La razón social");
    }

    public String getTelefono() {
        return telefono;
    }

    public String getEmail() {
        return email;
    }
}
