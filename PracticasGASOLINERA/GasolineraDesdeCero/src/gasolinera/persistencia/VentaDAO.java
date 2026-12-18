package gasolinera.persistencia;

import java.math.BigDecimal;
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
 * DAO de ventas de tienda (tabla venta).
 *
 * El cliente puede ser null: así se registran las ventas anónimas (HU-29 y HU-47).
 * El precio total se guarda en la cabecera para compararlo con los cobros.
 */
public class VentaDAO {

    /** Inserta la cabecera. Devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, String referenciaTicket, int estacionId,
                        int empleadoId, Integer clienteId, LocalDateTime fechaHora,
                        String estado, BigDecimal importeTotal) throws SQLException {
        String sql = "INSERT INTO venta "
                + "(referencia_ticket, estacion_id, empleado_id, cliente_id, fecha_hora, estado, importe_total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, referenciaTicket);
            ps.setInt(2, estacionId);
            ps.setInt(3, empleadoId);
            if (clienteId == null) {
                ps.setNull(4, java.sql.Types.INTEGER);
            } else {
                ps.setInt(4, clienteId);
            }
            ps.setTimestamp(5, Timestamp.valueOf(fechaHora));
            ps.setString(6, estado);
            ps.setBigDecimal(7, importeTotal);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la venta.");
            }
        }
    }

    public boolean existeReferencia(Connection conexion, String referencia) throws SQLException {
        String sql = "SELECT 1 FROM venta WHERE referencia_ticket = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, referencia);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Actualiza el total y el estado una vez calculadas las líneas. */
    public int actualizarImporteEstado(Connection conexion, int ventaId,
                                       BigDecimal importeTotal, String estado) throws SQLException {
        String sql = "UPDATE venta SET importe_total = ?, estado = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setBigDecimal(1, importeTotal);
            ps.setString(2, estado);
            ps.setInt(3, ventaId);
            return ps.executeUpdate();
        }
    }

    /** Cambia solo el estado (por ejemplo, a PAGADA). */
    public int actualizarEstado(Connection conexion, int ventaId, String estado) throws SQLException {
        String sql = "UPDATE venta SET estado = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setInt(2, ventaId);
            return ps.executeUpdate();
        }
    }

    /**
     * Datos básicos de una venta para el servicio:
     * [0] referencia, [1] estacionId, [2] empleadoId, [3] clienteId (puede ser null),
     * [4] fechaHora, [5] estado, [6] importeTotal.
     * Devuelve null si la venta no existe.
     */
    public Object[] buscarCabecera(Connection conexion, int ventaId) throws SQLException {
        String sql = "SELECT referencia_ticket, estacion_id, empleado_id, cliente_id, "
                + "fecha_hora, estado, importe_total FROM venta WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Object clienteId = rs.getObject("cliente_id");
                return new Object[] {
                        rs.getString("referencia_ticket"),
                        rs.getInt("estacion_id"),
                        rs.getInt("empleado_id"),
                        clienteId == null ? null : ((Number) clienteId).intValue(),
                        rs.getTimestamp("fecha_hora").toLocalDateTime(),
                        rs.getString("estado"),
                        rs.getBigDecimal("importe_total")
                };
            }
        }
    }

    /** Estado de pago de una venta, o null si no existe. */
    public String buscarEstado(Connection conexion, int ventaId) throws SQLException {
        String sql = "SELECT estado FROM venta WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("estado") : null;
            }
        }
    }

    /** Listado de tickets con estado y total. */
    public List<String> listarResumidos(Connection conexion) throws SQLException {
        String sql = "SELECT v.id, v.referencia_ticket, v.fecha_hora, v.estado, v.importe_total, "
                + "e.codigo AS estacion, em.codigo AS empleado, "
                + "(SELECT COALESCE(SUM(c.importe), 0) FROM cobro c WHERE c.venta_id = v.id) AS cobrado "
                + "FROM venta v JOIN estacion e ON e.id = v.estacion_id "
                + "JOIN empleado em ON em.id = v.empleado_id ORDER BY v.id";
        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add("ID " + rs.getInt("id")
                        + " | ticket " + rs.getString("referencia_ticket")
                        + " | estación " + rs.getString("estacion")
                        + " | empleado " + rs.getString("empleado")
                        + " | " + rs.getTimestamp("fecha_hora").toLocalDateTime()
                        + " | " + rs.getString("estado")
                        + " | total " + rs.getBigDecimal("importe_total")
                        + " | cobrado " + rs.getBigDecimal("cobrado"));
            }
        }
        return filas;
    }

    /** Cabecera legible de un ticket. */
    public List<String> buscarTicket(Connection conexion, int ventaId) throws SQLException {
        List<String> filas = new ArrayList<String>();
        String cabecera = "SELECT v.referencia_ticket, v.fecha_hora, v.estado, v.importe_total, "
                + "e.codigo AS estacion, em.codigo AS empleado, "
                + "cl.codigo AS cliente, cl.nombre AS nombre_cliente "
                + "FROM venta v JOIN estacion e ON e.id = v.estacion_id "
                + "JOIN empleado em ON em.id = v.empleado_id "
                + "LEFT JOIN cliente cl ON cl.id = v.cliente_id WHERE v.id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(cabecera)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return filas;
                }
                String cliente = rs.getString("cliente") == null
                        ? "anónimo" : rs.getString("cliente") + " (" + rs.getString("nombre_cliente") + ")";
                filas.add("Ticket " + rs.getString("referencia_ticket")
                        + " | estación " + rs.getString("estacion")
                        + " | empleado " + rs.getString("empleado")
                        + " | fecha " + rs.getTimestamp("fecha_hora").toLocalDateTime()
                        + " | cliente " + cliente
                        + " | estado " + rs.getString("estado")
                        + " | total " + rs.getBigDecimal("importe_total") + " €");
            }
        }
        return filas;
    }
}
