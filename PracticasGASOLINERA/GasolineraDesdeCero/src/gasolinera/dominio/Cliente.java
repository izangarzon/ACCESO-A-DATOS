package gasolinera.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Cliente registrado en la tienda. No representa a quien compra sin identificarse. */
public class Cliente {

    private final int id;
    private final String codigo;
    private String nombre;
    private String telefono;
    private String email;
    private String matricula;
    private TarjetaFidelizacion tarjeta;
    private final List<InscripcionCampania> inscripciones;

    public Cliente(int id, String codigo, String nombre, String telefono,
                   String email, String matricula) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.codigo = Validaciones.textoObligatorio(codigo, "El código de cliente");
        setNombre(nombre);
        setContacto(telefono, email);
        this.matricula = Validaciones.textoOpcional(matricula, "La matrícula");
        this.inscripciones = new ArrayList<>();
    }

    /*
     * Criterio de contacto de los clientes: Hay que poder localizar al cliente,
     * pero no se le exige facilitar todos los medios. Por eso se admite cualquier
     * combinación en la que esté presente al menos uno de los dos: teléfono o email.
     * Ninguno es obligatorio por separado; lo que se prohíbe es que falten los dos,
     * porque entonces no habría forma de contactar con ese cliente.
     * Es el mismo criterio que se aplicó a los empleados, para no tener dos reglas
     * distintas dentro del mismo modelo.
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

    /** Asigna una tarjeta libre. La tarjeta queda vinculada a este cliente. */
    public void asignarTarjeta(TarjetaFidelizacion tarjeta, LocalDate fechaAsignacion) {
        Objects.requireNonNull(tarjeta, "La tarjeta no puede ser null.");
        if (this.tarjeta != null) {
            throw new IllegalArgumentException("El cliente ya tiene una tarjeta asignada.");
        }
        // Tarjeta valida que esté libre y que la fecha no sea anterior a la emisión.
        tarjeta.asignarA(this, fechaAsignacion);
        this.tarjeta = tarjeta;
    }

    /** Devuelve la tarjeta al lote de tarjetas sin titular. */
    public void liberarTarjeta() {
        if (tarjeta == null) {
            throw new IllegalStateException("El cliente no tiene tarjeta asignada.");
        }
        tarjeta.liberarDe(this);
        tarjeta = null;
    }

    /** La llama InscripcionCampania al construirse. No se exige tener tarjeta. */
    void registrarInscripcion(InscripcionCampania inscripcion) {
        inscripciones.add(Objects.requireNonNull(inscripcion, "La inscripción no puede ser null."));
    }

    public boolean estaInscritoEn(Campania campania) {
        Objects.requireNonNull(campania, "La campaña no puede ser null.");
        for (InscripcionCampania inscripcion : inscripciones) {
            if (inscripcion.getCampania().equals(campania)) {
                return true;
            }
        }
        return false;
    }

    /** Vista de solo lectura: la lista solo la cambia InscripcionCampania. */
    public List<InscripcionCampania> getInscripciones() {
        return Collections.unmodifiableList(inscripciones);
    }

    public int getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = Validaciones.textoObligatorio(nombre, "El nombre del cliente");
    }

    public String getTelefono() {
        return telefono;
    }

    public String getEmail() {
        return email;
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = Validaciones.textoOpcional(matricula, "La matrícula");
    }

    public TarjetaFidelizacion getTarjeta() {
        return tarjeta;
    }
}
