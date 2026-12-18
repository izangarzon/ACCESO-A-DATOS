package gasolinera.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de incidencias de trabajo (tabla incidencia).
 *
 * El responsable es OPCIONAL: una incidencia se abre sin él y se asigna después.
 * MySQL comprueba con un CHECK que una incidencia ABIERTA no tenga responsable.
 */
public class IncidenciaDAO {

    /** Abre una incidencia: siempre queda ABIERTA y sin responsable. */
    public int insertar(Connection conexion, String referencia, int estacionId,
                        String descripcion, LocalDateTime fechaHoraApertura) throws SQLException {
        String sql = "INSERT INTO incidencia "
                + "(referencia, estacion_id, descripcion, fecha_hora_apertura, estado) "
                + "VALUES (?, ?, ?, ?, 'ABIERTA')";
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, referencia);
            ps.setInt(2, estacionId);
            ps.setString(3, descripcion);
            ps.setTimestamp(4, Timestamp.valueOf(fechaHoraApertura));
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la incidencia.");
            }
        }
    }

    public boolean existeReferencia(Connection conexion, String referencia) throws SQLException {
        String sql = "SELECT 1 FROM incidencia WHERE referencia = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, referencia);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Datos de una incidencia:
     * [0] referencia, [1] estacionId, [2] responsableId (puede ser null),
     * [3] descripcion, [4] fechaApertura, [5] estado. Devuelve null si no existe.
     */
    public Object[] buscarPorId(Connection conexion, int incidenciaId) throws SQLException {
        String sql = "SELECT referencia, estacion_id, empleado_responsable_id, descripcion, "
                + "fecha_hora_apertura, estado FROM incidencia WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, incidenciaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Object responsable = rs.getObject("empleado_responsable_id");
                return new Object[] {
                        rs.getString("referencia"),
                        rs.getInt("estacion_id"),
                        responsable == null ? null : ((Number) responsable).intValue(),
                        rs.getString("descripcion"),
                        rs.getTimestamp("fecha_hora_apertura").toLocalDateTime(),
                        rs.getString("estado")
                };
            }
        }
    }

    /** Asigna, reasigna o quita responsable; el estado se actualiza en la misma sentencia. */
    public int actualizarResponsable(Connection conexion, int incidenciaId,
                                     Integer responsableId, String estado) throws SQLException {
        String sql = "UPDATE incidencia SET empleado_responsable_id = ?, estado = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            if (responsableId == null) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, responsableId);
            }
            ps.setString(2, estado);
            ps.setInt(3, incidenciaId);
            return ps.executeUpdate();
        }
    }

    /** Cambia solo el estado (por ejemplo, a RESUELTA). */
    public int actualizarEstado(Connection conexion, int incidenciaId, String estado)
            throws SQLException {
        String sql = "UPDATE incidencia SET estado = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setInt(2, incidenciaId);
            return ps.executeUpdate();
        }
    }

    public List<String> listarTodas(Connection conexion) throws SQLException {
        return listar(conexion, null, null);
    }

    public List<String> listarPorEstado(Connection conexion, String estado) throws SQLException {
        return listar(conexion, "WHERE i.estado = ?", estado);
    }

    public List<String> listarPorEstacion(Connection conexion, int estacionId) throws SQLException {
        return listar(conexion, "WHERE i.estacion_id = ?", estacionId);
    }

    public List<String> listarPorEmpleado(Connection conexion, int empleadoId) throws SQLException {
        return listar(conexion, "WHERE i.empleado_responsable_id = ?", empleadoId);
    }

    public List<String> listarSinResponsable(Connection conexion) throws SQLException {
        return listar(conexion, "WHERE i.empleado_responsable_id IS NULL", null);
    }

    /** Consulta con un filtro fijo escrito aquí; el valor del filtro siempre va como parámetro. */
    private List<String> listar(Connection conexion, String filtro, Object valor) throws SQLException {
        String sql = "SELECT i.id, i.referencia, i.estado, i.descripcion, i.fecha_hora_apertura, "
                + "e.codigo AS estacion, em.codigo AS responsable "
                + "FROM incidencia i "
                + "JOIN estacion e ON e.id = i.estacion_id "
                + "LEFT JOIN empleado em ON em.id = i.empleado_responsable_id "
                + (filtro == null ? "" : filtro + " ")
                + "ORDER BY i.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            if (valor != null) {
                if (valor instanceof Number) {
                    ps.setInt(1, ((Number) valor).intValue());
                } else {
                    ps.setString(1, valor.toString());
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String responsable = rs.getString("responsable") == null
                            ? "sin asignar" : rs.getString("responsable");
                    filas.add("ID " + rs.getInt("id")
                            + " | " + rs.getString("referencia")
                            + " | " + rs.getString("estado")
                            + " | estación " + rs.getString("estacion")
                            + " | responsable " + responsable
                            + " | " + rs.getTimestamp("fecha_hora_apertura").toLocalDateTime()
                            + " | " + rs.getString("descripcion"));
                }
            }
        }
        return filas;
    }
}
