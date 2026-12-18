package gasolinera.persistencia;

import gasolinera.dominio.Cliente;
import gasolinera.dominio.TarjetaFidelizacion;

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
 * DAO de tarjetas de fidelización (tabla tarjeta_fidelizacion).
 *
 * Una tarjeta puede estar en un lote sin titular: cliente_id y fecha_asignacion
 * son NULL en ese caso. MySQL lo controla con el CHECK de la tabla.
 */
public class TarjetaFidelizacionDAO {

    /** Da de alta una tarjeta sin titular (HU-26). */
    public int insertar(Connection conexion, String numero, LocalDate fechaEmision) throws SQLException {
        String sql = "INSERT INTO tarjeta_fidelizacion (numero, fecha_emision) VALUES (?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, numero);
            ps.setDate(2, Date.valueOf(fechaEmision));
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se obtuvo el id generado de la tarjeta.");
            }
        }
    }

    /** Comprueba si ya existe una tarjeta con ese número, tenga o no titular. */
    public boolean existeNumero(Connection conexion, String numero) throws SQLException {
        String sql = "SELECT 1 FROM tarjeta_fidelizacion WHERE numero = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Busca una tarjeta libre por su número impreso. Devuelve null si no está libre. */
    public TarjetaFidelizacion buscarLibrePorNumero(Connection conexion, String numero) throws SQLException {
        String sql = "SELECT id, numero, fecha_emision FROM tarjeta_fidelizacion "
                + "WHERE numero = ? AND cliente_id IS NULL";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new TarjetaFidelizacion(
                            rs.getInt("id"),
                            rs.getString("numero"),
                            rs.getDate("fecha_emision").toLocalDate()
                    );
                }
                return null;
            }
        }
    }

    /** Lista tarjetas del lote que todavía no tienen titular (HU-28). */
    public List<TarjetaFidelizacion> listarLibres(Connection conexion) throws SQLException {
        String sql = "SELECT id, numero, fecha_emision FROM tarjeta_fidelizacion "
                + "WHERE cliente_id IS NULL ORDER BY numero";

        List<TarjetaFidelizacion> tarjetas = new ArrayList<TarjetaFidelizacion>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                tarjetas.add(new TarjetaFidelizacion(
                        rs.getInt("id"),
                        rs.getString("numero"),
                        rs.getDate("fecha_emision").toLocalDate()
                ));
            }
        }
        return tarjetas;
    }

    /**
     * Carga las tarjetas asignadas y las vincula a los clientes recibidos.
     *
     * Se recibe la lista de clientes ya cargada para que la tarjeta apunte al
     * MISMO objeto Cliente que se muestra en el menú. Así no hay dos copias
     * del mismo cliente con datos distintos.
     */
    public void cargarAsignadasEnClientes(Connection conexion, List<Cliente> clientes) throws SQLException {
        String sql = "SELECT id, numero, fecha_emision, cliente_id, fecha_asignacion "
                + "FROM tarjeta_fidelizacion WHERE cliente_id IS NOT NULL ORDER BY id";

        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int clienteId = rs.getInt("cliente_id");
                Cliente titular = null;
                for (Cliente cliente : clientes) {
                    if (cliente.getId() == clienteId) {
                        titular = cliente;
                        break;
                    }
                }
                if (titular == null) {
                    throw new SQLException("La tarjeta apunta a un cliente inexistente: " + clienteId);
                }

                TarjetaFidelizacion tarjeta = new TarjetaFidelizacion(
                        rs.getInt("id"),
                        rs.getString("numero"),
                        rs.getDate("fecha_emision").toLocalDate()
                );

                // Cliente.asignarTarjeta valida que no tenga otra y que la fecha
                // no sea anterior a la emisión; mantiene las dos referencias.
                titular.asignarTarjeta(tarjeta, rs.getDate("fecha_asignacion").toLocalDate());
            }
        }
    }

    /**
     * Asigna una tarjeta libre a un cliente (HU-27).
     * La condición `cliente_id IS NULL` evita reasignar una tarjeta ocupada:
     * si otro terminal la asignó antes, esta UPDATE no afecta filas.
     */
    public int asignar(Connection conexion, int tarjetaId, int clienteId,
                       LocalDate fechaAsignacion) throws SQLException {
        String sql = "UPDATE tarjeta_fidelizacion "
                + "SET cliente_id = ?, fecha_asignacion = ? "
                + "WHERE id = ? AND cliente_id IS NULL";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, clienteId);
            ps.setDate(2, Date.valueOf(fechaAsignacion));
            ps.setInt(3, tarjetaId);
            return ps.executeUpdate();
        }
    }
}
