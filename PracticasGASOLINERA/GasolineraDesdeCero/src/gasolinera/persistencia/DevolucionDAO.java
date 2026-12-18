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
 * DAO de devoluciones (tabla devolucion).
 *
 * Cada devolución guarda su propia cantidad e importe; la línea de venta
 * original NO se modifica. Las sumas por línea sirven para no devolver más
 * de lo comprado cuando hay varias devoluciones sucesivas (HU-55).
 */
public class DevolucionDAO {

    /** Inserta una devolución y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, int lineaVentaId, int empleadoId,
                        BigDecimal cantidad, String motivo, LocalDateTime fechaHora,
                        BigDecimal importeReintegrado, boolean aptaVenta) throws SQLException {
        String sql = "INSERT INTO devolucion "
                + "(linea_venta_id, empleado_id, cantidad, motivo, fecha_hora, "
                + "importe_reintegrado, apta_venta) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, lineaVentaId);
            ps.setInt(2, empleadoId);
            ps.setBigDecimal(3, cantidad);
            ps.setString(4, motivo);
            ps.setTimestamp(5, Timestamp.valueOf(fechaHora));
            ps.setBigDecimal(6, importeReintegrado);
            // TINYINT(1): 1 = se puede volver a vender, 0 = no.
            ps.setInt(7, aptaVenta ? 1 : 0);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la devolución.");
            }
        }
    }

    /** Unidades ya devueltas de una línea. Devuelve 0 si no hay ninguna. */
    public BigDecimal sumarCantidadPorLinea(Connection conexion, int lineaVentaId)
            throws SQLException {
        return sumar(conexion,
                "SELECT COALESCE(SUM(cantidad), 0) FROM devolucion WHERE linea_venta_id = ?",
                lineaVentaId);
    }

    /** Dinero ya reintegrado de una línea. Sirve para limitar el siguiente reintegro. */
    public BigDecimal sumarImportePorLinea(Connection conexion, int lineaVentaId)
            throws SQLException {
        return sumar(conexion,
                "SELECT COALESCE(SUM(importe_reintegrado), 0) FROM devolucion WHERE linea_venta_id = ?",
                lineaVentaId);
    }

    private BigDecimal sumar(Connection conexion, String sql, int lineaVentaId) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, lineaVentaId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    /** Devoluciones de una línea concreta (HU-59). */
    public List<String> listarPorLinea(Connection conexion, int lineaVentaId) throws SQLException {
        String sql = "SELECT d.id, d.cantidad, d.motivo, d.fecha_hora, "
                + "d.importe_reintegrado, d.apta_venta, e.codigo AS empleado "
                + "FROM devolucion d JOIN empleado e ON e.id = d.empleado_id "
                + "WHERE d.linea_venta_id = ? ORDER BY d.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, lineaVentaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(formatear(rs));
                }
            }
        }
        return filas;
    }

    /** Devoluciones de todas las líneas de un ticket (HU-59). */
    public List<String> listarPorTicket(Connection conexion, int ventaId) throws SQLException {
        String sql = "SELECT d.id, d.cantidad, d.motivo, d.fecha_hora, "
                + "d.importe_reintegrado, d.apta_venta, e.codigo AS empleado "
                + "FROM devolucion d "
                + "JOIN linea_venta l ON l.id = d.linea_venta_id "
                + "JOIN empleado e ON e.id = d.empleado_id "
                + "WHERE l.venta_id = ? ORDER BY d.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(formatear(rs));
                }
            }
        }
        return filas;
    }

    /** Todas las devoluciones, con ticket y producto para poder localizarlas. */
    public List<String> listarTodas(Connection conexion) throws SQLException {
        String sql = "SELECT d.id, d.cantidad, d.motivo, d.fecha_hora, "
                + "d.importe_reintegrado, d.apta_venta, e.codigo AS empleado, "
                + "v.referencia_ticket, p.referencia AS producto "
                + "FROM devolucion d "
                + "JOIN empleado e ON e.id = d.empleado_id "
                + "JOIN linea_venta l ON l.id = d.linea_venta_id "
                + "JOIN venta v ON v.id = l.venta_id "
                + "JOIN producto p ON p.id = l.producto_id ORDER BY d.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String fila = "Ticket " + rs.getString("referencia_ticket")
                        + " | producto " + rs.getString("producto") + " | ";
                filas.add(fila + formatear(rs));
            }
        }
        return filas;
    }

    /** Convierte una fila en texto legible; la usan los tres listados. */
    private String formatear(ResultSet rs) throws SQLException {
        boolean apta = rs.getInt("apta_venta") == 1;
        return "Devolución " + rs.getInt("id")
                + " | cantidad " + rs.getBigDecimal("cantidad")
                + " | reintegro " + rs.getBigDecimal("importe_reintegrado") + " €"
                + " | motivo " + rs.getString("motivo")
                + " | empleado " + rs.getString("empleado")
                + " | " + rs.getTimestamp("fecha_hora").toLocalDateTime()
                + " | apta para venta: " + (apta ? "sí" : "no");
    }
}
