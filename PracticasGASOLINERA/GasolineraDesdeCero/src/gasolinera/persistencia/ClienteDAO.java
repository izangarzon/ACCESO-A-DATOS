package gasolinera.persistencia;

import gasolinera.dominio.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de clientes (tabla cliente) para la Fase 2.
 *
 * NO sustituye a los clientes CSV/JSON de la Fase 1: es una tabla separada.
 * El cliente anónimo de una compra no se guarda aquí; se guardaría en la venta.
 */
public class ClienteDAO {

    /** Inserta un cliente y devuelve el id generado por MySQL. */
    public int insertar(Connection conexion, String codigo, String nombre, String telefono,
                        String email, String matricula) throws SQLException {
        String sql = "INSERT INTO cliente (codigo, nombre, telefono, email, matricula) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, codigo);
            ps.setString(2, nombre);
            // setString con null guarda NULL en MySQL. Así se respeta el CHECK:
            // al menos teléfono o email deben tener valor.
            ps.setString(3, telefono);
            ps.setString(4, email);
            ps.setString(5, matricula);

            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado del cliente.");
            }
        }
    }

    /** Comprueba si ya existe el código de negocio del cliente. */
    public boolean existeCodigo(Connection conexion, String codigo) throws SQLException {
        String sql = "SELECT 1 FROM cliente WHERE codigo = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Busca un cliente por id. Devuelve null si no existe. */
    public Cliente buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id, codigo, nombre, telefono, email, matricula "
                + "FROM cliente WHERE id = ?";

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

    /** Lista los clientes ordenados por id. */
    public List<Cliente> listarTodos(Connection conexion) throws SQLException {
        String sql = "SELECT id, codigo, nombre, telefono, email, matricula "
                + "FROM cliente ORDER BY id";

        List<Cliente> clientes = new ArrayList<Cliente>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                clientes.add(mapear(rs));
            }
        }
        return clientes;
    }

    /**
     * Convierte una fila en objeto de dominio.
     * Se usa el constructor real para que se apliquen las validaciones Java
     * (por ejemplo, al menos un medio de contacto).
     */
    private Cliente mapear(ResultSet rs) throws SQLException {
        return new Cliente(
                rs.getInt("id"),
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getString("telefono"),
                rs.getString("email"),
                rs.getString("matricula")
        );
    }
}
