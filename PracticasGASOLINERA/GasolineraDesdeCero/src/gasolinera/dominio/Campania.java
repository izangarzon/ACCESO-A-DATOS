package gasolinera.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Campaña promocional. Puede registrarse antes de tener ningún inscrito. */
public class Campania {

    private final int id;
    private final String codigo;
    private String nombre;
    private String descripcion;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private final List<InscripcionCampania> inscripciones;

    public Campania(int id, String codigo, String nombre, String descripcion,
                    LocalDate fechaInicio, LocalDate fechaFin) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.codigo = Validaciones.textoObligatorio(codigo, "El código de campaña");
        setNombre(nombre);
        setDescripcion(descripcion);
        setFechas(fechaInicio, fechaFin);
        this.inscripciones = new ArrayList<>();
    }

    /** Las dos fechas se validan juntas: la fin nunca puede ser anterior a la inicio. */
    public final void setFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        Objects.requireNonNull(fechaInicio, "La fecha de inicio no puede ser null.");
        Objects.requireNonNull(fechaFin, "La fecha de fin no puede ser null.");
        if (fechaFin.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
    }

    /** Alta de una inscripción. InscripcionCampania valida el duplicado y las fechas. */
    public InscripcionCampania inscribir(int id, Cliente cliente, LocalDate fechaInscripcion) {
        return new InscripcionCampania(id, this, cliente, fechaInscripcion);
    }

    public boolean tieneInscrito(Cliente cliente) {
        Objects.requireNonNull(cliente, "El cliente no puede ser null.");
        for (InscripcionCampania inscripcion : inscripciones) {
            if (inscripcion.getCliente().equals(cliente)) {
                return true;
            }
        }
        return false;
    }

    /** La llama InscripcionCampania al construirse. */
    void registrarInscripcion(InscripcionCampania inscripcion) {
        inscripciones.add(Objects.requireNonNull(inscripcion, "La inscripción no puede ser null."));
    }

    /** Vista de solo lectura: la lista solo la cambia InscripcionCampania. */
    public List<InscripcionCampania> getInscripciones() {
        return Collections.unmodifiableList(inscripciones);
    }

    public String getResumen() {
        return codigo + " - " + nombre + " | " + fechaInicio + " a " + fechaFin
                + " | inscritos: " + inscripciones.size();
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
        this.nombre = Validaciones.textoObligatorio(nombre, "El nombre de la campaña");
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = Validaciones.textoObligatorio(descripcion, "La descripción de la campaña");
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }
}
