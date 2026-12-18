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
 * DAO de acuerdos de suministro (tabla acuerdo_suministro).
 *
 * Devuelve datos simples para listados; la lógica de "no borrar el último"
 * se comprueba en el servicio.
 */
public class AcuerdoSuministroDAO {

    public int insertar(Connection conexion, int proveedorId, int productoId,
                        String referenciaProveedor, BigDecimal precioCompra,
                        int plazoEntregaDias) throws SQLException {
        String sql = "INSERT INTO acuerdo_suministro "
                + "(proveedor_id, producto_id, referencia_proveedor, precio_compra, plazo_entrega_dias) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, proveedorId);
            ps.setInt(2, productoId);
            ps.setString(3, referenciaProveedor);
            ps.setBigDecimal(4, precioCompra);
            ps.setInt(5, plazoEntregaDias);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado del acuerdo.");
            }
        }
    }

    /** Lista acuerdos con nombres para mostrar en menú (HU-38). */
    public List<String> listarResumidos(Connection conexion) throws SQLException {
        String sql = "SELECT a.id, p.codigo AS proveedor, pr.referencia AS producto, "
                + "a.referencia_proveedor, a.precio_compra, a.plazo_entrega_dias "
                + "FROM acuerdo_suministro a "
                + "JOIN proveedor p ON p.id = a.proveedor_id "
                + "JOIN producto pr ON pr.id = a.producto_id "
                + "ORDER BY a.id";

        List<String> acuerdos = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                acuerdos.add("ID " + rs.getInt("id")
                        + " | proveedor " + rs.getString("proveedor")
                        + " | producto " + rs.getString("producto")
                        + " | ref.proveedor " + rs.getString("referencia_proveedor")
                        + " | compra " + rs.getBigDecimal("precio_compra")
                        + " | plazo " + rs.getInt("plazo_entrega_dias") + " días");
            }
        }
        return acuerdos;
    }

    public boolean existePorProveedorYProducto(Connection conexion, int proveedorId, int productoId) throws SQLException {
        String sql = "SELECT 1 FROM acuerdo_suministro WHERE proveedor_id = ? AND producto_id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, proveedorId);
            ps.setInt(2, productoId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int contarPorProveedor(Connection conexion, int proveedorId) throws SQLException {
        return contar(conexion, "SELECT COUNT(*) FROM acuerdo_suministro WHERE proveedor_id = ?", proveedorId);
    }

    public int contarPorProducto(Connection conexion, int productoId) throws SQLException {
        return contar(conexion, "SELECT COUNT(*) FROM acuerdo_suministro WHERE producto_id = ?", productoId);
    }

    private int contar(Connection conexion, String sql, int id) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Devuelve ids [proveedorId, productoId] o null si no existe. */
    public int[] buscarProveedorYProducto(Connection conexion, int acuerdoId) throws SQLException {
        String sql = "SELECT proveedor_id, producto_id FROM acuerdo_suministro WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, acuerdoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new int[] { rs.getInt("proveedor_id"), rs.getInt("producto_id") };
                }
                return null;
            }
        }
    }

    /** Actualiza condiciones del acuerdo (HU-40). */
    public int actualizar(Connection conexion, int acuerdoId, String referenciaProveedor,
                          BigDecimal precioCompra, int plazoEntregaDias) throws SQLException {
        String sql = "UPDATE acuerdo_suministro SET referencia_proveedor = ?, precio_compra = ?, "
                + "plazo_entrega_dias = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, referenciaProveedor);
            ps.setBigDecimal(2, precioCompra);
            ps.setInt(3, plazoEntregaDias);
            ps.setInt(4, acuerdoId);
            return ps.executeUpdate();
        }
    }

    /** Borra un acuerdo por id (la regla de "último acuerdo" se comprueba antes). */
    public int eliminar(Connection conexion, int acuerdoId) throws SQLException {
        String sql = "DELETE FROM acuerdo_suministro WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, acuerdoId);
            return ps.executeUpdate();
        }
    }
}
