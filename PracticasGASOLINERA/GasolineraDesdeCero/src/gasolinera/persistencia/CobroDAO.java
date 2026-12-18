package gasolinera.persistencia;

import gasolinera.dominio.MedioPago;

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
 * DAO de cobros de ventas de tienda (tabla cobro).
 *
 * Son cobros nuevos de la Fase 2: no sustituyen a los pagos de combustible
 * guardados en CSV/JSON por la clase Pago de la Fase 1.
 */
public class CobroDAO {

    public int insertar(Connection conexion, int ventaId, BigDecimal importe,
                        LocalDateTime fechaHora, MedioPago medioPago) throws SQLException {
        String sql = "INSERT INTO cobro (venta_id, importe, fecha_hora, medio_pago) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, ventaId);
            ps.setBigDecimal(2, importe);
            ps.setTimestamp(3, Timestamp.valueOf(fechaHora));
            ps.setString(4, medioPago.name());
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado del cobro.");
            }
        }
    }

    /** Suma de cobros ya registrados; sirve para decidir el estado de la venta. */
    public BigDecimal sumarPorVenta(Connection conexion, int ventaId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(importe), 0) FROM cobro WHERE venta_id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    public List<String> listarPorVenta(Connection conexion, int ventaId) throws SQLException {
        String sql = "SELECT id, importe, fecha_hora, medio_pago FROM cobro "
                + "WHERE venta_id = ? ORDER BY id";
        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add("  Cobro " + rs.getInt("id") + " | " + rs.getString("medio_pago")
                            + " | " + rs.getBigDecimal("importe") + " € | "
                            + rs.getTimestamp("fecha_hora").toLocalDateTime());
                }
            }
        }
        return filas;
    }
}
