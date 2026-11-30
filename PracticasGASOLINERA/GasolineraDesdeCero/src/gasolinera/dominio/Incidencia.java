package gasolinera.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Incidencia de una estación. Puede abrirse sin responsable y solo conserva
 * quién la atiende ahora, sin mezclarlo con supervisores ni funciones.
 */
public class Incidencia {

    private final int id;
    private final String referencia;
    private final Estacion estacion;
    private String descripcion;
    private final LocalDateTime fechaHoraApertura;
    private EstadoIncidencia estado;
    private Empleado responsable;

    public Incidencia(int id, String referencia, Estacion estacion, String descripcion,
                      LocalDateTime fechaHoraApertura) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.referencia = Validaciones.textoObligatorio(referencia, "La referencia de incidencia");
        this.estacion = Objects.requireNonNull(estacion, "La estación no puede ser null.");
        setDescripcion(descripcion);
        this.fechaHoraApertura = Objects.requireNonNull(
                fechaHoraApertura, "La fecha y hora de apertura no pueden ser null.");
        this.estado = EstadoIncidencia.ABIERTA;
        this.responsable = null;
    }

    /** El responsable debe trabajar en la estación donde ocurre la incidencia. */
    public void asignarResponsable(Empleado responsable) {
        Objects.requireNonNull(responsable, "El responsable no puede ser null.");
        if (estado == EstadoIncidencia.RESUELTA) {
            throw new IllegalStateException("La incidencia ya está resuelta.");
        }
        if (responsable.getEstacion() != estacion) {
            throw new IllegalArgumentException(
                    "El responsable debe trabajar en la estación de la incidencia.");
        }
        this.responsable = responsable;
        this.estado = EstadoIncidencia.EN_CURSO;
    }

    /** Deja la incidencia abierta y sin responsable otra vez. */
    public void liberarResponsable() {
        if (estado == EstadoIncidencia.RESUELTA) {
            throw new IllegalStateException("La incidencia ya está resuelta.");
        }
        if (responsable == null) {
            throw new IllegalStateException("La incidencia no tiene responsable.");
        }
        this.responsable = null;
        this.estado = EstadoIncidencia.ABIERTA;
    }

    /** Al resolver se conserva el responsable que la atendió. */
    public void resolver() {
        if (responsable == null) {
            throw new IllegalStateException("La incidencia no tiene responsable.");
        }
        this.estado = EstadoIncidencia.RESUELTA;
    }

    public String getResumen() {
        return referencia + " | " + estado + " | " + descripcion
                + " | responsable: " + (responsable == null
                    ? "sin asignar" : responsable.getNombre());
    }

    public int getId() {
        return id;
    }

    public String getReferencia() {
        return referencia;
    }

    public Estacion getEstacion() {
        return estacion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = Validaciones.textoObligatorio(descripcion, "La descripción de la incidencia");
    }

    public LocalDateTime getFechaHoraApertura() {
        return fechaHoraApertura;
    }

    public EstadoIncidencia getEstado() {
        return estado;
    }

    public Empleado getResponsable() {
        return responsable;
    }
}
