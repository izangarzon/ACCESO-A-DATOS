package gasolinera.servicios;

import gasolinera.dominio.EstadoIncidencia;
import gasolinera.dominio.Incidencia;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.EmpleadoDAO;
import gasolinera.persistencia.EstacionDAO;
import gasolinera.persistencia.IncidenciaDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Servicio de incidencias de trabajo (HU-61 a HU-65).
 *
 * Reglas aplicadas:
 * - Una incidencia se abre sin responsable (HU-61 y HU-63).
 * - El responsable debe trabajar en la MISMA estación (HU-62).
 * - Se puede reasignar o dejar sin responsable mientras no esté resuelta (HU-63).
 * - Al resolver se conserva el responsable actual (HU-64).
 *
 * Nota: la clase de dominio Incidencia compara estaciones con `!=` (identidad de
 * objeto). Al leer de MySQL cada DAO crea un objeto distinto, así que aquí se
 * comparan los IDs de estación. Es la misma comprobación, hecha con datos de BD.
 */
public class ServicioIncidencias {

    private final IncidenciaDAO incidenciaDAO;
    private final EstacionDAO estacionDAO;
    private final EmpleadoDAO empleadoDAO;

    public ServicioIncidencias() {
        this.incidenciaDAO = new IncidenciaDAO();
        this.estacionDAO = new EstacionDAO();
        this.empleadoDAO = new EmpleadoDAO();
    }

    /** HU-61 y HU-63: abre una incidencia en estado ABIERTA y sin responsable. */
    public Incidencia abrirIncidencia(String referencia, int estacionId, String descripcion,
                                      LocalDateTime fechaHoraApertura) throws SQLException {
        if (referencia == null || referencia.isBlank()) {
            throw new IllegalArgumentException("La referencia de la incidencia es obligatoria.");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción de la incidencia es obligatoria.");
        }
        if (fechaHoraApertura == null) {
            throw new IllegalArgumentException("La fecha y hora de apertura son obligatorias.");
        }

        String textoReferencia = referencia.trim();
        try (Connection conexion = ConexionMySQL.getConnection()) {
            if (incidenciaDAO.existeReferencia(conexion, textoReferencia)) {
                throw new IllegalArgumentException("Ya existe una incidencia con esa referencia.");
            }
            gasolinera.dominio.Estacion estacion = estacionDAO.buscarPorId(conexion, estacionId);
            if (estacion == null) {
                throw new IllegalArgumentException("No existe una estación con ese id.");
            }

            int id = incidenciaDAO.insertar(conexion, textoReferencia, estacionId,
                    descripcion.trim(), fechaHoraApertura);
            // Se construye con el id real de MySQL para aplicar las reglas del dominio.
            return new Incidencia(id, textoReferencia, estacion, descripcion.trim(), fechaHoraApertura);
        }
    }

    /** HU-62 y HU-63: asigna o cambia el responsable; pasa a EN_CURSO. */
    public void asignarResponsable(int incidenciaId, int empleadoId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Object[] datos = incidenciaDAO.buscarPorId(conexion, incidenciaId);
            validarModificable(datos);

            int estacionIncidencia = ((Number) datos[1]).intValue();
            gasolinera.dominio.Empleado empleado = empleadoDAO.buscarPorId(conexion, empleadoId);
            if (empleado == null) {
                throw new IllegalArgumentException("No existe un empleado con ese id.");
            }
            if (empleado.getEstacion().getId() != estacionIncidencia) {
                throw new IllegalArgumentException(
                        "El responsable debe trabajar en la estación de la incidencia.");
            }

            int filas = incidenciaDAO.actualizarResponsable(conexion, incidenciaId,
                    empleadoId, EstadoIncidencia.EN_CURSO.name());
            comprobarActualizacion(filas);
        }
    }

    /** HU-63: deja la incidencia ABIERTA y sin responsable. */
    public void liberarResponsable(int incidenciaId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Object[] datos = incidenciaDAO.buscarPorId(conexion, incidenciaId);
            validarModificable(datos);
            if (datos[2] == null) {
                throw new IllegalStateException("La incidencia ya está sin responsable.");
            }
            int filas = incidenciaDAO.actualizarResponsable(conexion, incidenciaId,
                    null, EstadoIncidencia.ABIERTA.name());
            comprobarActualizacion(filas);
        }
    }

    /** HU-64: resuelve la incidencia conservando al responsable. */
    public void resolver(int incidenciaId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Object[] datos = incidenciaDAO.buscarPorId(conexion, incidenciaId);
            if (datos == null) {
                throw new IllegalArgumentException("No existe una incidencia con ese id.");
            }
            if (EstadoIncidencia.RESUELTA.name().equals(datos[5])) {
                throw new IllegalStateException("La incidencia ya está resuelta.");
            }
            if (datos[2] == null) {
                throw new IllegalStateException("La incidencia no tiene responsable.");
            }
            int filas = incidenciaDAO.actualizarEstado(conexion, incidenciaId,
                    EstadoIncidencia.RESUELTA.name());
            comprobarActualizacion(filas);
        }
    }

    /** Todas las incidencias para el menú. */
    public List<String> listarTodas() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return incidenciaDAO.listarTodas(conexion);
        }
    }

    /** HU-65: filtro por estado usando el enum Java. */
    public List<String> listarPorEstado(String estado) throws SQLException {
        EstadoIncidencia valor;
        try {
            valor = EstadoIncidencia.valueOf(estado.trim().toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Estado no válido. Escribe ABIERTA, EN_CURSO o RESUELTA.");
        }
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return incidenciaDAO.listarPorEstado(conexion, valor.name());
        }
    }

    /** HU-65: filtro por estación. */
    public List<String> listarPorEstacion(int estacionId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return incidenciaDAO.listarPorEstacion(conexion, estacionId);
        }
    }

    /** HU-65: filtro por empleado responsable. */
    public List<String> listarPorEmpleado(int empleadoId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return incidenciaDAO.listarPorEmpleado(conexion, empleadoId);
        }
    }

    /** HU-65: incidencias todavía sin asignar. */
    public List<String> listarSinResponsable() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return incidenciaDAO.listarSinResponsable(conexion);
        }
    }

    /** Comprobaciones comunes para asignar y liberar. */
    private void validarModificable(Object[] datos) {
        if (datos == null) {
            throw new IllegalArgumentException("No existe una incidencia con ese id.");
        }
        if (EstadoIncidencia.RESUELTA.name().equals(datos[5])) {
            throw new IllegalStateException("La incidencia ya está resuelta.");
        }
    }

    private void comprobarActualizacion(int filas) throws SQLException {
        if (filas == 0) {
            throw new SQLException("No se pudo actualizar la incidencia.");
        }
    }
}
