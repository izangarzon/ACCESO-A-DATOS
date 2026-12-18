package gasolinera.persistencia;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de líneas de venta (tabla linea_venta).
 *
 * Cada línea guarda el precio cobrado en su momento. Por eso los tickets
 * antiguos no cambian cuando después se modifica el catálogo (HU-48 y HU-70).
 */
public class LineaVentaDAO {

    public int insertar(Connection conexion, int ventaId, int productoId, int numeroOrden,
                        BigDecimal cantidad, BigDecimal precioUnitario,
                        BigDecimal importe) throws SQLException {
        String sql = "INSERT INTO linea_venta "
                + "(venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, ventaId);
            ps.setInt(2, productoId);
            ps.setInt(3, numeroOrden);
            ps.setBigDecimal(4, cantidad);
            ps.setBigDecimal(5, precioUnitario);
            ps.setBigDecimal(6, importe);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la línea de venta.");
            }
        }
    }

    /** Líneas legibles de un ticket. */
    public List<String> listarPorVenta(Connection conexion, int ventaId) throws SQLException {
        String sql = "SELECT l.id, l.numero_orden, p.referencia, p.descripcion, "
                + "l.cantidad, l.precio_unitario, l.importe "
                + "FROM linea_venta l JOIN producto p ON p.id = l.producto_id "
                + "WHERE l.venta_id = ? ORDER BY l.numero_orden";
        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add("  " + rs.getInt("numero_orden") + ". " + rs.getString("referencia")
                            + " (" + rs.getString("descripcion") + ") | id línea " + rs.getInt("id")
                            + " | " + rs.getBigDecimal("cantidad") + " x "
                            + rs.getBigDecimal("precio_unitario") + " = "
                            + rs.getBigDecimal("importe") + " €");
                }
            }
        }
        return filas;
    }

    /**
     * Datos de una línea para devoluciones:
     * [0] ventaId, [1] productoId, [2] numeroOrden, [3] cantidad,
     * [4] precioUnitario, [5] importe. Devuelve null si no existe.
     */
    public Object[] buscarDatosLinea(Connection conexion, int lineaId) throws SQLException {
        String sql = "SELECT venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe "
                + "FROM linea_venta WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, lineaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Object[] {
                        rs.getInt("venta_id"),
                        rs.getInt("producto_id"),
                        rs.getInt("numero_orden"),
                        rs.getBigDecimal("cantidad"),
                        rs.getBigDecimal("precio_unitario"),
                        rs.getBigDecimal("importe")
                };
            }
        }
    }

    /**
     * Bloquea la fila de la línea mientras se calcula lo que queda por devolver.
     * Así, dos terminales que devuelven la misma línea a la vez se serializan
     * y la segunda vuelve a contar con los datos ya actualizados (HU-57).
     */
    public void bloquearPorId(Connection conexion, int lineaId) throws SQLException {
        String sql = "SELECT id FROM linea_venta WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, lineaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("No existe una línea de venta con id " + lineaId + ".");
                }
            }
        }
    }

    /** Líneas disponibles para elegir en el menú de devoluciones. */
    public List<String> listarTodas(Connection conexion) throws SQLException {
        String sql = "SELECT l.id, v.referencia_ticket, v.estado, p.referencia, "
                + "l.cantidad, l.precio_unitario FROM linea_venta l "
                + "JOIN venta v ON v.id = l.venta_id "
                + "JOIN producto p ON p.id = l.producto_id ORDER BY l.id";
        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add("  Línea " + rs.getInt("id") + " | ticket " + rs.getString("referencia_ticket")
                        + " (" + rs.getString("estado") + ") | producto " + rs.getString("referencia")
                        + " | " + rs.getBigDecimal("cantidad") + " x "
                        + rs.getBigDecimal("precio_unitario") + " €");
            }
        }
        return filas;
    }
}
