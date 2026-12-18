package gasolinera.persistencia;

import gasolinera.dominio.Cajero;
import gasolinera.dominio.Expendedor;
import gasolinera.dominio.Funcion;
import gasolinera.dominio.JefeEstacion;
import gasolinera.dominio.ResponsableTienda;
import gasolinera.dominio.TipoFuncion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO del catálogo de funciones (tabla funcion).
 *
 * La columna tipo indica qué subclase Java corresponde. Así, una función
 * CAJERO se convierte en Cajero, una EXPENDEDOR en Expendedor, etc.
 */
public class FuncionDAO {

    public List<Funcion> listarTodas(Connection conexion) throws SQLException {
        String sql = "SELECT id, codigo, nombre, descripcion, tipo FROM funcion ORDER BY id";
        List<Funcion> funciones = new ArrayList<Funcion>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                funciones.add(mapear(rs));
            }
        }
        return funciones;
    }

    public Funcion buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = "SELECT id, codigo, nombre, descripcion, tipo FROM funcion WHERE id = ?";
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

    private Funcion mapear(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String codigo = rs.getString("codigo");
        String nombre = rs.getString("nombre");
        String descripcion = rs.getString("descripcion");
        TipoFuncion tipo = TipoFuncion.valueOf(rs.getString("tipo"));

        switch (tipo) {
            case CAJERO:
                return new Cajero(id, codigo, nombre, descripcion);
            case EXPENDEDOR:
                return new Expendedor(id, codigo, nombre, descripcion);
            case RESPONSABLE_TIENDA:
                return new ResponsableTienda(id, codigo, nombre, descripcion);
            case JEFE_ESTACION:
                return new JefeEstacion(id, codigo, nombre, descripcion);
            default:
                throw new SQLException("Tipo de función desconocido: " + tipo);
        }
    }
}
