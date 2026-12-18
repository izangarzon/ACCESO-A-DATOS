package gasolinera.persistencia;

import gasolinera.dominio.ConfiguracionFacturacion;
import gasolinera.dominio.Estacion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DAO de la ficha de facturación (tabla configuracion_facturacion).
 *
 * Cada estación tiene exactamente una ficha. Esta regla se refuerza en MySQL
 * con UNIQUE(estacion_id) y en el servicio con la transacción de alta conjunta.
 */
public class ConfiguracionFacturacionDAO {

    /** Inserta la ficha y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, int estacionId, String codigo, String serieTickets,
                        int siguienteNumero, String textoPie) throws SQLException {
        String sql = "INSERT INTO configuracion_facturacion "
                + "(codigo, estacion_id, serie_tickets, siguiente_numero, texto_pie) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, codigo);
            ps.setInt(2, estacionId);
            ps.setString(3, serieTickets);
            ps.setInt(4, siguienteNumero);
            ps.setString(5, textoPie);

            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la configuración de facturación.");
            }
        }
    }

    /**
     * Actualiza los datos modificables de la ficha de una estación (HU-12).
     * El código de la ficha no se cambia por ser la referencia de negocio.
     * Devuelve el número de filas afectadas.
     */
    public int actualizarPorEstacion(Connection conexion, int estacionId, String serieTickets,
                                     int siguienteNumero, String textoPie) throws SQLException {
        String sql = "UPDATE configuracion_facturacion "
                + "SET serie_tickets = ?, siguiente_numero = ?, texto_pie = ? "
                + "WHERE estacion_id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, serieTickets);
            ps.setInt(2, siguienteNumero);
            ps.setString(3, textoPie);
            ps.setInt(4, estacionId);
            return ps.executeUpdate();
        }
    }

    /**
     * Busca la ficha de una estación. Devuelve null si no existe.
     * Recibe la Estacion ya cargada para poder construir el objeto de dominio.
     */
    public ConfiguracionFacturacion buscarPorEstacion(Connection conexion, Estacion estacion) throws SQLException {
        String sql = "SELECT id, codigo, serie_tickets, siguiente_numero, texto_pie "
                + "FROM configuracion_facturacion WHERE estacion_id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, estacion.getId());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new ConfiguracionFacturacion(
                            rs.getInt("id"),
                            rs.getString("codigo"),
                            estacion,
                            rs.getString("serie_tickets"),
                            rs.getInt("siguiente_numero"),
                            rs.getString("texto_pie")
                    );
                }
                return null;
            }
        }
    }
}
