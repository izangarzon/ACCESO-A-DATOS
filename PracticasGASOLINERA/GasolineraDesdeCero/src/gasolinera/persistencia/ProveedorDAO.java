package gasolinera.persistencia;

import gasolinera.dominio.Proveedor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** DAO de proveedores (tabla proveedor). Solo SQL, sin lógica de negocio. */
public class ProveedorDAO {

    public int insertar(Connection conexion, String codigo, String identificacionFiscal,
                        String razonSocial, String telefono, String email) throws SQLException {
        String sql = "INSERT INTO proveedor (codigo, identificacion_fiscal, razon_social, telefono, email) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, codigo);
            ps.setString(2, identificacionFiscal);
            ps.setString(3, razonSocial);
            ps.setString(4, telefono);
            ps.setString(5, email);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado del proveedor.");
            }
        }
    }

    public Proveedor buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id, codigo, identificacion_fiscal, razon_social, telefono, email "
                + "FROM proveedor WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
                return null;
            }
        }
    }

    public List<Proveedor> listarTodos(Connection conexion) throws SQLException {
        String sql = "SELECT id, codigo, identificacion_fiscal, razon_social, telefono, email "
                + "FROM proveedor ORDER BY id";
        List<Proveedor> proveedores = new ArrayList<Proveedor>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                proveedores.add(mapear(rs));
            }
        }
        return proveedores;
    }

    public boolean existeCodigo(Connection conexion, String codigo) throws SQLException {
        String sql = "SELECT 1 FROM proveedor WHERE codigo = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Proveedor mapear(ResultSet rs) throws SQLException {
        return new Proveedor(
                rs.getInt("id"),
                rs.getString("codigo"),
                rs.getString("identificacion_fiscal"),
                rs.getString("razon_social"),
                rs.getString("telefono"),
                rs.getString("email")
        );
    }
}
