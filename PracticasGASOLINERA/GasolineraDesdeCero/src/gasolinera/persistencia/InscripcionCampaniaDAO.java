package gasolinera.persistencia;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de inscripciones en campañas (tabla inscripcion_campania).
 *
 * MySQL impide repetir la pareja campania+cliente con UNIQUE.
 * Además, un cliente debe existir en la tabla cliente (FK); no hace falta tarjeta.
 */
public class InscripcionCampaniaDAO {

    /** Inserta una inscripción y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, int campaniaId, int clienteId,
                        LocalDate fechaInscripcion) throws SQLException {
        String sql = "INSERT INTO inscripcion_campania (campania_id, cliente_id, fecha_inscripcion) "
                + "VALUES (?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, campaniaId);
            ps.setInt(2, clienteId);
            ps.setDate(3, Date.valueOf(fechaInscripcion));
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la inscripción.");
            }
        }
    }

    /** Comprueba si el cliente ya está inscrito en esa campaña. */
    public boolean existeInscripcion(Connection conexion, int campaniaId, int clienteId) throws SQLException {
        String sql = "SELECT 1 FROM inscripcion_campania WHERE campania_id = ? AND cliente_id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, campaniaId);
            ps.setInt(2, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Lista inscripciones con nombres legibles (HU-42, HU-44). */
    public List<String> listarResumidos(Connection conexion) throws SQLException {
        String sql = "SELECT i.id, c.codigo AS codigo_campania, cl.codigo AS codigo_cliente, "
                + "cl.nombre AS nombre_cliente, i.fecha_inscripcion "
                + "FROM inscripcion_campania i "
                + "JOIN campania c ON c.id = i.campania_id "
                + "JOIN cliente cl ON cl.id = i.cliente_id "
                + "ORDER BY i.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add("ID " + rs.getInt("id")
                        + " | campaña " + rs.getString("codigo_campania")
                        + " | cliente " + rs.getString("codigo_cliente")
                        + " (" + rs.getString("nombre_cliente") + ")"
                        + " | fecha " + rs.getDate("fecha_inscripcion").toLocalDate());
            }
        }
        return filas;
    }

    /** Campañas sin ningún inscrito (HU-43). */
    public List<String> listarCampaniasSinInscritos(Connection conexion) throws SQLException {
        String sql = "SELECT c.codigo, c.nombre FROM campania c "
                + "LEFT JOIN inscripcion_campania i ON i.campania_id = c.id "
                + "WHERE i.id IS NULL ORDER BY c.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(rs.getString("codigo") + " - " + rs.getString("nombre"));
            }
        }
        return filas;
    }

    /** Clientes registrados que no están en ninguna campaña (HU-43). */
    public List<String> listarClientesSinCampanias(Connection conexion) throws SQLException {
        String sql = "SELECT cl.codigo, cl.nombre FROM cliente cl "
                + "LEFT JOIN inscripcion_campania i ON i.cliente_id = cl.id "
                + "WHERE i.id IS NULL ORDER BY cl.id";

        List<String> filas = new ArrayList<String>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(rs.getString("codigo") + " - " + rs.getString("nombre"));
            }
        }
        return filas;
    }

    /** Número de inscritos de una campaña; sirve para comprobar inscripciones múltiples. */
    public int contarPorCampania(Connection conexion, int campaniaId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM inscripcion_campania WHERE campania_id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, campaniaId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Número de campañas de un cliente; sirve para comprobar inscripciones en ambos sentidos. */
    public int contarPorCliente(Connection conexion, int clienteId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM inscripcion_campania WHERE cliente_id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
