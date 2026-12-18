package gasolinera.persistencia;

import gasolinera.dominio.TipoFuncion;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de periodos de función (tabla asignacion_funcion) y de sus condiciones.
 *
 * Un empleado puede tener varias funciones distintas a la vez, pero no dos
 * periodos de LA MISMA función solapados. Eso se comprueba antes de insertar.
 */
public class AsignacionFuncionDAO {

    /** Inserta el periodo. Devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, int empleadoId, int funcionId,
                        LocalDateTime desde, LocalDateTime hasta) throws SQLException {
        String sql = "INSERT INTO asignacion_funcion (empleado_id, funcion_id, desde, hasta) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, empleadoId);
            ps.setInt(2, funcionId);
            ps.setTimestamp(3, Timestamp.valueOf(desde));
            ps.setTimestamp(4, hasta == null ? null : Timestamp.valueOf(hasta));
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la asignación.");
            }
        }
    }

    /**
     * Inserta la condición que corresponde al tipo de función y devuelve su id.
     * Los parámetros que no corresponden al tipo se ignoran (se pasan como null).
     */
    public int insertarCondicion(Connection conexion, int asignacionId, TipoFuncion tipo,
                                 BigDecimal limiteDevoluciones, String numeroAcreditacion,
                                 LocalDate caducidadAcreditacion, BigDecimal presupuestoCompras,
                                 Integer nivelAutorizacion) throws SQLException {
        String sql;
        switch (tipo) {
            case CAJERO:
                sql = "INSERT INTO condicion_cajero (asignacion_id, limite_devoluciones) VALUES (?, ?)";
                break;
            case EXPENDEDOR:
                sql = "INSERT INTO condicion_expendedor "
                        + "(asignacion_id, numero_acreditacion, caducidad_acreditacion) VALUES (?, ?, ?)";
                break;
            case RESPONSABLE_TIENDA:
                sql = "INSERT INTO condicion_responsable_tienda "
                        + "(asignacion_id, presupuesto_compras) VALUES (?, ?)";
                break;
            case JEFE_ESTACION:
                sql = "INSERT INTO condicion_jefe_estacion (asignacion_id, nivel_autorizacion) VALUES (?, ?)";
                break;
            default:
                throw new SQLException("Tipo de función desconocido: " + tipo);
        }

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, asignacionId);
            switch (tipo) {
                case CAJERO:
                    ps.setBigDecimal(2, limiteDevoluciones);
                    break;
                case EXPENDEDOR:
                    ps.setString(2, numeroAcreditacion);
                    ps.setDate(3, Date.valueOf(caducidadAcreditacion));
                    break;
                case RESPONSABLE_TIENDA:
                    ps.setBigDecimal(2, presupuestoCompras);
                    break;
                case JEFE_ESTACION:
                    ps.setInt(2, nivelAutorizacion);
                    break;
                default:
                    break;
            }
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la condición.");
            }
        }
    }

    /**
     * Comprueba si el periodo nuevo se solapa con otro de LA MISMA función.
     * Un periodo abierto (hasta NULL) se trata como si terminara en el futuro.
     */
    public boolean existeSolape(Connection conexion, int empleadoId, int funcionId,
                                LocalDateTime desde, LocalDateTime hasta) throws SQLException {
        String sql = "SELECT 1 FROM asignacion_funcion "
                + "WHERE empleado_id = ? AND funcion_id = ? "
                + "AND ? < COALESCE(hasta, '9999-12-31 23:59:59') "
                + "AND COALESCE(?, '9999-12-31 23:59:59') > desde";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, empleadoId);
            ps.setInt(2, funcionId);
            ps.setTimestamp(3, Timestamp.valueOf(desde));
            ps.setTimestamp(4, hasta == null ? null : Timestamp.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Cierra un periodo vigente. Devuelve 0 si no existe o ya estaba cerrado. */
    public int finalizar(Connection conexion, int asignacionId, LocalDateTime hasta) throws SQLException {
        String sql = "UPDATE asignacion_funcion SET hasta = ? WHERE id = ? AND hasta IS NULL";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(hasta));
            ps.setInt(2, asignacionId);
            return ps.executeUpdate();
        }
    }

    /** Fecha de inicio del periodo; sirve para validar la fecha de fin. */
    public LocalDateTime buscarDesde(Connection conexion, int asignacionId) throws SQLException {
        String sql = "SELECT desde FROM asignacion_funcion WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, asignacionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getTimestamp("desde").toLocalDateTime();
                }
                return null;
            }
        }
    }

    /** Historial completo con nombres legibles (HU-17, HU-18, HU-19). */
    public List<String> listarResumidos(Connection conexion) throws SQLException {
        return listar(conexion, null);
    }

    /** Historial de un solo empleado. */
    public List<String> listarPorEmpleado(Connection conexion, int empleadoId) throws SQLException {
        return listar(conexion, empleadoId);
    }

    private List<String> listar(Connection conexion, Integer empleadoId) throws SQLException {
        String sql = "SELECT a.id, e.codigo AS empleado, f.codigo AS funcion, "
                + "a.desde, a.hasta FROM asignacion_funcion a "
                + "JOIN empleado e ON e.id = a.empleado_id "
                + "JOIN funcion f ON f.id = a.funcion_id ";
        if (empleadoId != null) {
            sql += "WHERE a.empleado_id = ? ";
        }
        sql += "ORDER BY a.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            if (empleadoId != null) {
                ps.setInt(1, empleadoId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp hasta = rs.getTimestamp("hasta");
                    filas.add("ID " + rs.getInt("id")
                            + " | empleado " + rs.getString("empleado")
                            + " | función " + rs.getString("funcion")
                            + " | desde " + rs.getTimestamp("desde").toLocalDateTime()
                            + " | hasta " + (hasta == null ? "vigente" : hasta.toLocalDateTime())
                    );
                }
            }
        }
        return filas;
    }
}
