package gasolinera.persistencia;

import gasolinera.dominio.Estacion;
import gasolinera.dominio.EstadoServicio;
import gasolinera.dominio.Surtidor;
import gasolinera.dominio.TipoCombustible;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de surtidores (tabla surtidor).
 *
 * Un surtidor pertenece siempre a una estación.
 * La regla "no dejar a la estación sin surtidores" se controla en Java/servicio
 * cuando exista la operación de baja; en el alta conjunta se inserta el primero.
 */
public class SurtidorDAO {

    /** Inserta un surtidor y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, int estacionId, String codigoEquipo, int numeroVisible,
                        TipoCombustible tipoCombustible, EstadoServicio estadoServicio) throws SQLException {
        String sql = "INSERT INTO surtidor "
                + "(estacion_id, codigo_equipo, numero_visible, tipo_combustible, estado_servicio) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, estacionId);
            ps.setString(2, codigoEquipo);
            ps.setInt(3, numeroVisible);
            // Guardamos el nombre del enum, que coincide con el CHECK de la BD.
            ps.setString(4, tipoCombustible.name());
            ps.setString(5, estadoServicio.name());

            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado del surtidor.");
            }
        }
    }

    /** Carga los surtidores de una estación y los añade al objeto Estacion. */
    public List<Surtidor> listarPorEstacion(Connection conexion, Estacion estacion) throws SQLException {
        String sql = "SELECT id, codigo_equipo, numero_visible, tipo_combustible, estado_servicio "
                + "FROM surtidor WHERE estacion_id = ? ORDER BY numero_visible";

        List<Surtidor> surtidores = new ArrayList<Surtidor>();

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, estacion.getId());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Surtidor surtidor = new Surtidor(
                            rs.getInt("id"),
                            estacion,
                            rs.getString("codigo_equipo"),
                            rs.getInt("numero_visible"),
                            TipoCombustible.valueOf(rs.getString("tipo_combustible")),
                            EstadoServicio.valueOf(rs.getString("estado_servicio"))
                    );
                    surtidores.add(surtidor);
                }
            }
        }

        return surtidores;
    }

    /**
     * Busca un surtidor por id dentro de una estación (HU-15).
     * Devuelve null si no existe o si pertenece a otra estación.
     */
    public Surtidor buscarPorId(Connection conexion, Estacion estacion, int surtidorId) throws SQLException {
        String sql = "SELECT id, codigo_equipo, numero_visible, tipo_combustible, estado_servicio "
                + "FROM surtidor WHERE id = ? AND estacion_id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, surtidorId);
            ps.setInt(2, estacion.getId());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Surtidor(
                            rs.getInt("id"),
                            estacion,
                            rs.getString("codigo_equipo"),
                            rs.getInt("numero_visible"),
                            TipoCombustible.valueOf(rs.getString("tipo_combustible")),
                            EstadoServicio.valueOf(rs.getString("estado_servicio"))
                    );
                }
                return null;
            }
        }
    }

    /** Cuenta los surtidores de una estación. Se usa para no borrar el último (HU-13). */
    public int contarPorEstacion(Connection conexion, int estacionId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM surtidor WHERE estacion_id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, estacionId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Elimina un surtidor que pertenece a la estación indicada (HU-13). */
    public int eliminar(Connection conexion, int estacionId, int surtidorId) throws SQLException {
        String sql = "DELETE FROM surtidor WHERE id = ? AND estacion_id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, surtidorId);
            ps.setInt(2, estacionId);
            return ps.executeUpdate();
        }
    }

    /** Cambia el estado de servicio de un surtidor (HU-15). */
    public int cambiarEstado(Connection conexion, int estacionId, int surtidorId,
                             EstadoServicio estadoServicio) throws SQLException {
        String sql = "UPDATE surtidor SET estado_servicio = ? WHERE id = ? AND estacion_id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, estadoServicio.name());
            ps.setInt(2, surtidorId);
            ps.setInt(3, estacionId);
            return ps.executeUpdate();
        }
    }
}
