package gasolinera.persistencia;

import gasolinera.dominio.Estacion;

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
 * DAO de estaciones: aquí va SOLO el SQL de la tabla estacion.
 *
 * IMPORTANTE: esta clase no abre conexiones ni hace commit/rollback.
 * La conexión y la transacción las controla el servicio, porque una alta
 * completa necesita insertar varias tablas a la vez.
 */
public class EstacionDAO {

    /**
     * Inserta una estación y devuelve el id generado por MySQL (AUTO_INCREMENT).
     *
     * Se usa PreparedStatement para parametrizar los valores (RA2.i) y evitar
     * problemas con comillas o inyección SQL.
     */
    public int insertar(Connection conexion, String codigo, String nombre, String direccion,
                        String telefono, LocalDate fechaApertura) throws SQLException {
        String sql = "INSERT INTO estacion (codigo, nombre, direccion, telefono, fecha_apertura) "
                + "VALUES (?, ?, ?, ?, ?)";

        // try-with-resources cierra el PreparedStatement y el ResultSet aunque haya error.
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, codigo);
            ps.setString(2, nombre);
            ps.setString(3, direccion);
            ps.setString(4, telefono);
            ps.setDate(5, Date.valueOf(fechaApertura));

            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la estación.");
            }
        }
    }

    /**
     * Devuelve todas las estaciones ordenadas por id.
     * Solo carga datos de la tabla estacion; la ficha y los surtidores
     * se cargan aparte para no duplicar filas.
     */
    public List<Estacion> listarTodas(Connection conexion) throws SQLException {
        String sql = "SELECT id, codigo, nombre, direccion, telefono, fecha_apertura "
                + "FROM estacion ORDER BY id";

        List<Estacion> estaciones = new ArrayList<Estacion>();

        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Estacion estacion = new Estacion(
                        rs.getInt("id"),
                        rs.getString("codigo"),
                        rs.getString("nombre"),
                        rs.getString("direccion"),
                        rs.getString("telefono"),
                        rs.getDate("fecha_apertura").toLocalDate()
                );
                estaciones.add(estacion);
            }
        }

        return estaciones;
    }

    /**
     * Bloquea la fila de la estación dentro de una transacción.
     * Se usa antes de contar surtidores para que dos bajas simultáneas no
     * puedan eliminar los dos últimos surtidores a la vez (HU-13).
     */
    public void bloquearPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id FROM estacion WHERE id = ? FOR UPDATE";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("No existe una estación con ese id.");
                }
            }
        }
    }

    /**
     * Actualiza los datos modificables de una estación (HU-12).
     *
     * El código NO se cambia: es la referencia de negocio y en el modelo Java
     * es final. MySQL también tiene una restricción UNIQUE sobre ese campo.
     * Devuelve el número de filas afectadas (1 si ha ido bien, 0 si no existe).
     */
    public int actualizar(Connection conexion, int id, String nombre, String direccion,
                          String telefono, LocalDate fechaApertura) throws SQLException {
        String sql = "UPDATE estacion SET nombre = ?, direccion = ?, telefono = ?, "
                + "fecha_apertura = ? WHERE id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setString(2, direccion);
            ps.setString(3, telefono);
            ps.setDate(4, Date.valueOf(fechaApertura));
            ps.setInt(5, id);
            return ps.executeUpdate();
        }
    }

    /**
     * Busca una estación por su id. Devuelve null si no existe.
     */
    public Estacion buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id, codigo, nombre, direccion, telefono, fecha_apertura "
                + "FROM estacion WHERE id = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Estacion(
                            rs.getInt("id"),
                            rs.getString("codigo"),
                            rs.getString("nombre"),
                            rs.getString("direccion"),
                            rs.getString("telefono"),
                            rs.getDate("fecha_apertura").toLocalDate()
                    );
                }
                return null;
            }
        }
    }
}
