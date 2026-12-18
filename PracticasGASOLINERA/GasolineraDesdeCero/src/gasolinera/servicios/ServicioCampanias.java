package gasolinera.servicios;

import gasolinera.dominio.Campania;
import gasolinera.dominio.Cliente;
import gasolinera.dominio.InscripcionCampania;
import gasolinera.persistencia.CampaniaDAO;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.ClienteDAO;
import gasolinera.persistencia.InscripcionCampaniaDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Servicio de campañas promocionales (HU-41 a HU-45).
 *
 * Decisiones aplicadas:
 * - La fecha de inscripción DEBE estar dentro del periodo de la campaña,
 *   porque el dominio InscripcionCampania ya lo exige (HU-45).
 * - Un cliente puede estar en varias campañas, pero no repetir en la misma
 *   (HU-42 y HU-44). MySQL también lo impide con UNIQUE.
 */
public class ServicioCampanias {

    private final CampaniaDAO campaniaDAO;
    private final InscripcionCampaniaDAO inscripcionDAO;
    private final ClienteDAO clienteDAO;

    public ServicioCampanias() {
        this.campaniaDAO = new CampaniaDAO();
        this.inscripcionDAO = new InscripcionCampaniaDAO();
        this.clienteDAO = new ClienteDAO();
    }

    /** HU-41: alta de campaña. Valida fechas antes de tocar MySQL. */
    public Campania altaCampania(String codigo, String nombre, String descripcion,
                                 LocalDate fechaInicio, LocalDate fechaFin) throws SQLException {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código de campaña es obligatorio.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la campaña es obligatorio.");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción de la campaña es obligatoria.");
        }
        if (fechaInicio == null || fechaFin == null) {
            throw new IllegalArgumentException("Las fechas de la campaña son obligatorias.");
        }
        if (fechaFin.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }

        String codigoFinal = codigo.trim();
        try (Connection conexion = ConexionMySQL.getConnection()) {
            if (campaniaDAO.existeCodigo(conexion, codigoFinal)) {
                throw new IllegalArgumentException("Ya existe una campaña con ese código.");
            }

            int id = campaniaDAO.insertar(conexion, codigoFinal, nombre.trim(), descripcion.trim(),
                    fechaInicio, fechaFin);

            return new Campania(id, codigoFinal, nombre.trim(), descripcion.trim(), fechaInicio, fechaFin);
        }
    }

    /**
     * HU-42, HU-44 y HU-45: inscribir cliente en campaña.
     *
     * Validamos en Java para dar mensajes claros. La UNIQUE de MySQL es la
     * última barrera si dos terminales inscriben al mismo cliente a la vez.
     */
    public InscripcionCampania inscribirCliente(int campaniaId, int clienteId,
                                                LocalDate fechaInscripcion) throws SQLException {
        if (fechaInscripcion == null) {
            throw new IllegalArgumentException("La fecha de inscripción es obligatoria.");
        }

        try (Connection conexion = ConexionMySQL.getConnection()) {
            Campania campania = campaniaDAO.buscarPorId(conexion, campaniaId);
            if (campania == null) {
                throw new IllegalArgumentException("No existe una campaña con ese id.");
            }

            Cliente cliente = clienteDAO.buscarPorId(conexion, clienteId);
            if (cliente == null) {
                throw new IllegalArgumentException("No existe un cliente con ese id.");
            }

            if (inscripcionDAO.existeInscripcion(conexion, campaniaId, clienteId)) {
                throw new IllegalArgumentException("Ese cliente ya está inscrito en esta campaña.");
            }

            if (fechaInscripcion.isBefore(campania.getFechaInicio())
                    || fechaInscripcion.isAfter(campania.getFechaFin())) {
                throw new IllegalArgumentException(
                        "La fecha de inscripción debe estar dentro del periodo de la campaña.");
            }

            int id = inscripcionDAO.insertar(conexion, campaniaId, clienteId, fechaInscripcion);

            // Construimos el objeto de dominio con el id real. El constructor
            // vuelve a validar y mantiene las referencias cruzadas en memoria.
            return new InscripcionCampania(id, campania, cliente, fechaInscripcion);
        }
    }

    /** HU-38/HU-43: campañas con su número de inscritos. */
    public List<String> listarCampanias() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            List<String> filas = new ArrayList<String>();
            for (Campania campania : campaniaDAO.listarTodas(conexion)) {
                int inscritos = inscripcionDAO.contarPorCampania(conexion, campania.getId());
                filas.add(campania.getResumen() + " | inscritos BD: " + inscritos);
            }
            return filas;
        }
    }

    /** HU-42/HU-44: todas las inscripciones. */
    public List<String> listarInscripciones() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return inscripcionDAO.listarResumidos(conexion);
        }
    }

    /** HU-43: campañas sin inscritos. */
    public List<String> listarCampaniasSinInscritos() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return inscripcionDAO.listarCampaniasSinInscritos(conexion);
        }
    }

    /** HU-43: clientes sin campañas. */
    public List<String> listarClientesSinCampanias() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return inscripcionDAO.listarClientesSinCampanias(conexion);
        }
    }

    /** Apoyo para elegir campaña en el menú. */
    public List<Campania> campaniasParaMenu() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return campaniaDAO.listarTodas(conexion);
        }
    }
}
