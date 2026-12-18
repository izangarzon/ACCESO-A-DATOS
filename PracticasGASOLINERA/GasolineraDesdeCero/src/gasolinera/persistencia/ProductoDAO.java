package gasolinera.persistencia;

import gasolinera.dominio.EstadoProducto;
import gasolinera.dominio.Producto;
import gasolinera.dominio.ProductoEnvasado;
import gasolinera.dominio.ProductoGranel;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de productos (tabla producto).
 *
 * Solo contiene SQL. La decisión de cuándo hacer commit/rollback la toma el
 * servicio (aunque aquí casi todas las operaciones son de un solo paso).
 */
public class ProductoDAO {

    /** Inserta un producto y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, String referencia, String descripcion,
                        BigDecimal precioVenta, EstadoProducto estado,
                        String modalidad, String formatoEnvase,
                        Integer precisionPesada) throws SQLException {
        String sql = "INSERT INTO producto "
                + "(referencia, descripcion, precio_venta, estado, modalidad, formato_envase, precision_pesada) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, referencia);
            ps.setString(2, descripcion);
            ps.setBigDecimal(3, precioVenta);
            ps.setString(4, estado.name());
            ps.setString(5, modalidad);
            ps.setString(6, formatoEnvase);

            if (precisionPesada == null) {
                ps.setNull(7, java.sql.Types.INTEGER);
            } else {
                ps.setInt(7, precisionPesada);
            }

            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado del producto.");
            }
        }
    }

    /** Lista todos los productos del catálogo. */
    public List<Producto> listarTodos(Connection conexion) throws SQLException {
        String sql = "SELECT id, referencia, descripcion, precio_venta, estado, modalidad, "
                + "formato_envase, precision_pesada FROM producto ORDER BY id";

        List<Producto> productos = new ArrayList<Producto>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                productos.add(mapear(rs));
            }
        }
        return productos;
    }

    /** Busca un producto por id. Devuelve null si no existe. */
    public Producto buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id, referencia, descripcion, precio_venta, estado, modalidad, "
                + "formato_envase, precision_pesada FROM producto WHERE id = ?";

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

    /** Comprueba si ya existe una referencia de producto. */
    public boolean existeReferencia(Connection conexion, String referencia) throws SQLException {
        String sql = "SELECT 1 FROM producto WHERE referencia = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, referencia);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Cambia el precio vigente (HU-32).
     * No inserta en historial_precio: lo hace el trigger trg_producto_precio_historial.
     */
    public int actualizarPrecio(Connection conexion, int id, BigDecimal precioNuevo) throws SQLException {
        String sql = "UPDATE producto SET precio_venta = ? WHERE id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setBigDecimal(1, precioNuevo);
            ps.setInt(2, id);
            return ps.executeUpdate();
        }
    }

    /** Cambia el estado del producto (HU-34: retirar/reactivar). */
    public int cambiarEstado(Connection conexion, int id, EstadoProducto estado) throws SQLException {
        String sql = "UPDATE producto SET estado = ? WHERE id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, id);
            return ps.executeUpdate();
        }
    }

    /**
     * Convierte una fila SQL en el objeto de dominio correcto.
     * La modalidad es fija: ENVASADO -> ProductoEnvasado, GRANEL -> ProductoGranel.
     */
    private Producto mapear(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String referencia = rs.getString("referencia");
        String descripcion = rs.getString("descripcion");
        BigDecimal precioVenta = rs.getBigDecimal("precio_venta");
        EstadoProducto estado = EstadoProducto.valueOf(rs.getString("estado"));
        String modalidad = rs.getString("modalidad");

        if ("ENVASADO".equals(modalidad)) {
            return new ProductoEnvasado(id, referencia, descripcion, precioVenta, estado,
                    rs.getString("formato_envase"));
        }

        if ("GRANEL".equals(modalidad)) {
            return new ProductoGranel(id, referencia, descripcion, precioVenta, estado,
                    rs.getInt("precision_pesada"));
        }

        throw new SQLException("Modalidad de producto desconocida: " + modalidad);
    }
}
