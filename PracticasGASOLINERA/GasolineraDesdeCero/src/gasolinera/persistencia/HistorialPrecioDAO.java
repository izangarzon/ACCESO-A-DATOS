package gasolinera.persistencia;

import gasolinera.dominio.CambioPrecio;
import gasolinera.dominio.Producto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de consulta del historial de precios (tabla historial_precio).
 *
 * IMPORTANTE: esta tabla la escribe el trigger de MySQL (02_triggers.sql).
 * Desde Java solo se consulta; no se hacen INSERT/UPDATE/DELETE aquí.
 */
public class HistorialPrecioDAO {

    /**
     * Lista el historial de un producto, del más reciente al más antiguo.
     * Se pasa el producto ya cargado para construir CambioPrecio.
     */
    public List<CambioPrecio> listarPorProducto(Connection conexion, Producto producto) throws SQLException {
        String sql = "SELECT id, precio_anterior, precio_nuevo, fecha_hora "
                + "FROM historial_precio WHERE producto_id = ? ORDER BY fecha_hora DESC, id DESC";

        List<CambioPrecio> cambios = new ArrayList<CambioPrecio>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, producto.getId());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cambios.add(new CambioPrecio(
                            rs.getInt("id"),
                            producto,
                            rs.getBigDecimal("precio_anterior"),
                            rs.getBigDecimal("precio_nuevo"),
                            rs.getTimestamp("fecha_hora").toLocalDateTime()
                    ));
                }
            }
        }
        return cambios;
    }
}
