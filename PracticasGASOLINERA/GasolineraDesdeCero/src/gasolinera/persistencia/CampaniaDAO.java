package gasolinera.persistencia;

import gasolinera.dominio.Campania;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** DAO de campañas promocionales (tabla campania). Solo contiene SQL. */
public class CampaniaDAO {

    /** Inserta una campaña y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, String codigo, String nombre, String descripcion,
                        LocalDate fechaInicio, LocalDate fechaFin) throws SQLException {
        String sql = "INSERT INTO campania (codigo, nombre, descripcion, fecha_inicio, fecha_fin) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, codigo);
            ps.setString(2, nombre);
            ps.setString(3, descripcion);
            ps.setDate(4, Date.valueOf(fechaInicio));
            ps.setDate(5, Date.valueOf(fechaFin));
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la campaña.");
            }
        }
    }

    /** Busca una campaña por id. Devuelve null si no existe. */
    public Campania buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id, codigo, nombre, descripcion, fecha_inicio, fecha_fin "
                + "FROM campania WHERE id = ?";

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

    /** Lista campañas; el número de inscritos se consulta aparte en InscripcionDAO. */
    public List<Campania> listarTodas(Connection conexion) throws SQLException {
        String sql = "SELECT id, codigo, nombre, descripcion, fecha_inicio, fecha_fin "
                + "FROM campania ORDER BY id";

        List<Campania> campanias = new ArrayList<Campania>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                campanias.add(mapear(rs));
            }
        }
        return campanias;
    }

    /** Comprueba si ya existe el código de negocio de la campaña. */
    public boolean existeCodigo(Connection conexion, String codigo) throws SQLException {
        String sql = "SELECT 1 FROM campania WHERE codigo = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Campania mapear(ResultSet rs) throws SQLException {
        return new Campania(
                rs.getInt("id"),
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getString("descripcion"),
                rs.getDate("fecha_inicio").toLocalDate(),
                rs.getDate("fecha_fin").toLocalDate()
        );
    }
}
