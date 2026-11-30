package gasolinera.dominio;

import java.time.LocalDate;
import java.util.Objects;

/** Inscripción de un cliente registrado en una campaña. No requiere tarjeta. */
public class InscripcionCampania {

    private final int id;
    private final Campania campania;
    private final Cliente cliente;
    private final LocalDate fechaInscripcion;

    public InscripcionCampania(int id, Campania campania, Cliente cliente,
                               LocalDate fechaInscripcion) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.campania = Objects.requireNonNull(campania, "La campaña no puede ser null.");
        this.cliente = Objects.requireNonNull(cliente, "El cliente no puede ser null.");
        this.fechaInscripcion = Objects.requireNonNull(
                fechaInscripcion, "La fecha de inscripción no puede ser null.");
        if (campania.tieneInscrito(cliente)) {
            throw new IllegalArgumentException("El cliente ya está inscrito en esta campaña.");
        }
        if (fechaInscripcion.isBefore(campania.getFechaInicio())
                || fechaInscripcion.isAfter(campania.getFechaFin())) {
            throw new IllegalArgumentException(
                    "La fecha de inscripción debe estar dentro del periodo de la campaña.");
        }
        // Solo se apunta en las dos listas si han pasado todas las validaciones.
        campania.registrarInscripcion(this);
        cliente.registrarInscripcion(this);
    }

    public String getResumen() {
        return cliente.getNombre() + " -> " + campania.getCodigo() + " el " + fechaInscripcion;
    }

    public int getId() {
        return id;
    }

    public Campania getCampania() {
        return campania;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public LocalDate getFechaInscripcion() {
        return fechaInscripcion;
    }
}
