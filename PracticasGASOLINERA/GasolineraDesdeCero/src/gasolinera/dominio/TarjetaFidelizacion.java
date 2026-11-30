package gasolinera.dominio;

import java.time.LocalDate;
import java.util.Objects;

/** Tarjeta de fidelización. Puede estar registrada sin titular. */
public class TarjetaFidelizacion {

    private final int id;
    private final String numero;
    private final LocalDate fechaEmision;
    private Cliente titular;
    private LocalDate fechaAsignacion;

    /** Alta de una tarjeta de un lote: todavía no tiene titular. */
    public TarjetaFidelizacion(int id, String numero, LocalDate fechaEmision) {
        this.id = Validaciones.enteroPositivo(id, "El ID");
        this.numero = Validaciones.textoObligatorio(numero, "El número de tarjeta");
        this.fechaEmision = Objects.requireNonNull(fechaEmision, "La fecha de emisión no puede ser null.");
    }

    /** La llama Cliente.asignarTarjeta para mantener coherentes las dos referencias. */
    void asignarA(Cliente cliente, LocalDate fechaAsignacion) {
        Objects.requireNonNull(cliente, "El titular no puede ser null.");
        Objects.requireNonNull(fechaAsignacion, "La fecha de asignación no puede ser null.");
        if (titular != null) {
            throw new IllegalArgumentException("La tarjeta ya tiene titular.");
        }
        if (fechaAsignacion.isBefore(fechaEmision)) {
            throw new IllegalArgumentException(
                    "La fecha de asignación no puede ser anterior a la de emisión.");
        }
        this.titular = cliente;
        this.fechaAsignacion = fechaAsignacion;
    }

    /** La llama Cliente.liberarTarjeta. Solo se puede liberar la tarjeta que tiene ese cliente. */
    void liberarDe(Cliente cliente) {
        if (titular != cliente) {
            throw new IllegalStateException("Ese cliente no es el titular de la tarjeta.");
        }
        titular = null;
        fechaAsignacion = null;
    }

    public boolean isAsignada() {
        return titular != null;
    }

    public String getResumen() {
        if (!isAsignada()) {
            return numero + " (sin titular, emitida el " + fechaEmision + ")";
        }
        return numero + " -> " + titular.getNombre() + " desde el " + fechaAsignacion;
    }

    public int getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public Cliente getTitular() {
        return titular;
    }

    public LocalDate getFechaAsignacion() {
        return fechaAsignacion;
    }
}
