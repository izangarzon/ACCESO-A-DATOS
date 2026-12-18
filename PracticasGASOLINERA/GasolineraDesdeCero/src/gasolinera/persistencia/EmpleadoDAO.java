package gasolinera.persistencia;

import gasolinera.dominio.Empleado;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de empleados (tabla empleado).
 *
 * La estación y el supervisor son la situación ACTUAL del empleado: al cambiarlos
 * no se tocan las ventas antiguas, porque cada venta guarda su propia estación.
 */
public class EmpleadoDAO {

    /** Inserta un empleado y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, String codigo, String dni, String nombre,
                        String telefono, String email, LocalDate fechaIncorporacion,
                        int estacionId) throws SQLException {
        String sql = "INSERT INTO empleado "
                + "(codigo, dni, nombre, telefono, email, fecha_incorporacion, estacion_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, codigo);
            ps.setString(2, dni);
            ps.setString(3, nombre);
            // setString con null guarda NULL; el CHECK de MySQL exige teléfono o email.
            ps.setString(4, telefono);
            ps.setString(5, email);
            ps.setDate(6, Date.valueOf(fechaIncorporacion));
            ps.setInt(7, estacionId);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado del empleado.");
            }
        }
    }

    /** Busca un empleado por id. Devuelve null si no existe. */
    public Empleado buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id, codigo, dni, nombre, telefono, email, fecha_incorporacion, "
                + "estacion_id, supervisor_id FROM empleado WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(conexion, rs);
                }
                return null;
            }
        }
    }

    /** Lista todos los empleados, con su estación y supervisor actuales. */
    public List<Empleado> listarTodos(Connection conexion) throws SQLException {
        String sql = "SELECT id, codigo, dni, nombre, telefono, email, fecha_incorporacion, "
                + "estacion_id, supervisor_id FROM empleado ORDER BY id";
        List<Empleado> empleados = new ArrayList<Empleado>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                empleados.add(mapear(conexion, rs));
            }
        }
        return empleados;
    }

    public boolean existeCodigo(Connection conexion, String codigo) throws SQLException {
        return existePorCampo(conexion, "codigo", codigo);
    }

    public boolean existeDni(Connection conexion, String dni) throws SQLException {
        return existePorCampo(conexion, "dni", dni);
    }

    private boolean existePorCampo(Connection conexion, String campo, String valor) throws SQLException {
        String sql = "SELECT 1 FROM empleado WHERE " + campo + " = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Cambia solo la estación actual (HU-20). */
    public int actualizarEstacion(Connection conexion, int empleadoId, int estacionId) throws SQLException {
        String sql = "UPDATE empleado SET estacion_id = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, estacionId);
            ps.setInt(2, empleadoId);
            return ps.executeUpdate();
        }
    }

    /** Cambia el supervisor; null lo deja sin supervisor. */
    public int actualizarSupervisor(Connection conexion, int empleadoId, Integer supervisorId)
            throws SQLException {
        String sql = "UPDATE empleado SET supervisor_id = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            if (supervisorId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, supervisorId);
            }
            ps.setInt(2, empleadoId);
            return ps.executeUpdate();
        }
    }

    /** HU-22: empleados que no tienen supervisor asignado. */
    public List<String> listarSinSupervisor(Connection conexion) throws SQLException {
        String sql = "SELECT codigo, nombre FROM empleado WHERE supervisor_id IS NULL ORDER BY id";
        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(rs.getString("codigo") + " - " + rs.getString("nombre"));
            }
        }
        return filas;
    }

    /** HU-22: supervisores que tienen más de un empleado a cargo. */
    public List<String> listarSupervisoresConVarios(Connection conexion) throws SQLException {
        String sql = "SELECT s.codigo, s.nombre, COUNT(e.id) AS cantidad "
                + "FROM empleado e JOIN empleado s ON s.id = e.supervisor_id "
                + "GROUP BY s.id, s.codigo, s.nombre HAVING COUNT(e.id) > 1 ORDER BY s.id";
        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(rs.getString("codigo") + " - " + rs.getString("nombre")
                        + " | a cargo: " + rs.getInt("cantidad"));
            }
        }
        return filas;
    }

    /** HU-23: empleados que ahora mismo no tienen ningún periodo de función vigente. */
    public List<String> listarSinFuncionActiva(Connection conexion) throws SQLException {
        String sql = "SELECT e.codigo, e.nombre FROM empleado e "
                + "WHERE NOT EXISTS (SELECT 1 FROM asignacion_funcion a "
                + "WHERE a.empleado_id = e.id AND a.hasta IS NULL) ORDER BY e.id";
        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(rs.getString("codigo") + " - " + rs.getString("nombre"));
            }
        }
        return filas;
    }

    /**
     * Convierte una fila en objeto de dominio. El supervisor se carga con otra
     * consulta sencilla; si no hay ciclos (el servicio los impide), termina.
     */
    private Empleado mapear(Connection conexion, ResultSet rs) throws SQLException {
        EstacionDAO estacionDAO = new EstacionDAO();
        Empleado empleado = new Empleado(
                rs.getInt("id"),
                rs.getString("codigo"),
                rs.getString("dni"),
                rs.getString("nombre"),
                rs.getString("telefono"),
                rs.getString("email"),
                rs.getDate("fecha_incorporacion").toLocalDate(),
                estacionDAO.buscarPorId(conexion, rs.getInt("estacion_id"))
        );

        Object supervisorId = rs.getObject("supervisor_id");
        if (supervisorId != null) {
            empleado.setSupervisor(buscarPorId(conexion, ((Number) supervisorId).intValue()));
        }
        return empleado;
    }
}
