package gasolinera.servicios;

import gasolinera.dominio.Producto;
import gasolinera.dominio.Proveedor;
import gasolinera.persistencia.AcuerdoSuministroDAO;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.ProductoDAO;
import gasolinera.persistencia.ProveedorDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Servicio de proveedores y acuerdos (HU-36 a HU-40).
 *
 * Regla importante: no se confirma un proveedor aislado. El alta crea proveedor
 * y su primer acuerdo en la misma transacción.
 */
public class ServicioProveedores {

    private final ProveedorDAO proveedorDAO;
    private final ProductoDAO productoDAO;
    private final AcuerdoSuministroDAO acuerdoDAO;

    public ServicioProveedores() {
        this.proveedorDAO = new ProveedorDAO();
        this.productoDAO = new ProductoDAO();
        this.acuerdoDAO = new AcuerdoSuministroDAO();
    }

    /**
     * HU-36: alta conjunta proveedor + primer acuerdo.
     * Si falla el acuerdo, se hace rollback y no queda el proveedor aislado.
     */
    public void altaProveedorConAcuerdo(String codigoProveedor, String identificacionFiscal,
                                        String razonSocial, String telefono, String email,
                                        int productoId, String referenciaProveedor,
                                        BigDecimal precioCompra, int plazoEntregaDias) throws SQLException {
        // Validamos datos básicos antes de abrir transacción.
        if (codigoProveedor == null || codigoProveedor.isBlank()) throw new IllegalArgumentException("El código del proveedor es obligatorio.");
        if (identificacionFiscal == null || identificacionFiscal.isBlank()) throw new IllegalArgumentException("La identificación fiscal es obligatoria.");
        if (razonSocial == null || razonSocial.isBlank()) throw new IllegalArgumentException("La razón social es obligatoria.");
        String tel = textoOpcional(telefono);
        String mail = textoOpcional(email);
        if (tel == null && mail == null) throw new IllegalArgumentException("Debe informarse al menos un medio de contacto.");
        validarAcuerdo(referenciaProveedor, precioCompra, plazoEntregaDias);

        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);
            try {
                if (proveedorDAO.existeCodigo(conexion, codigoProveedor.trim())) {
                    throw new IllegalArgumentException("Ya existe un proveedor con ese código.");
                }
                Producto producto = productoDAO.buscarPorId(conexion, productoId);
                if (producto == null) {
                    throw new IllegalArgumentException("No existe un producto con ese id.");
                }

                int proveedorId = proveedorDAO.insertar(conexion, codigoProveedor.trim(), identificacionFiscal.trim(),
                        razonSocial.trim(), tel, mail);

                // Insertamos el primer acuerdo en la misma transacción.
                acuerdoDAO.insertar(conexion, proveedorId, productoId, referenciaProveedor.trim(),
                        precioCompra, plazoEntregaDias);

                conexion.commit();
            } catch (Exception e) {
                // Si falla algo (por ejemplo producto inexistente o dato inválido), no se guarda nada.
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /** HU-37: añade un acuerdo entre un proveedor y un producto existentes. */
    public void anadirAcuerdo(int proveedorId, int productoId, String referenciaProveedor,
                              BigDecimal precioCompra, int plazoEntregaDias) throws SQLException {
        validarAcuerdo(referenciaProveedor, precioCompra, plazoEntregaDias);

        try (Connection conexion = ConexionMySQL.getConnection()) {
            Proveedor proveedor = proveedorDAO.buscarPorId(conexion, proveedorId);
            if (proveedor == null) throw new IllegalArgumentException("No existe un proveedor con ese id.");
            Producto producto = productoDAO.buscarPorId(conexion, productoId);
            if (producto == null) throw new IllegalArgumentException("No existe un producto con ese id.");

            if (acuerdoDAO.existePorProveedorYProducto(conexion, proveedorId, productoId)) {
                throw new IllegalArgumentException("Ya existe un acuerdo entre ese proveedor y ese producto.");
            }

            acuerdoDAO.insertar(conexion, proveedorId, productoId, referenciaProveedor.trim(), precioCompra, plazoEntregaDias);
        }
    }

    /** HU-38: listado de acuerdos. */
    public List<String> listarAcuerdos() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return acuerdoDAO.listarResumidos(conexion);
        }
    }

    public List<Proveedor> listarProveedores() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return proveedorDAO.listarTodos(conexion);
        }
    }

    /**
     * HU-39: elimina un acuerdo solo si no es el último del proveedor ni del producto.
     * Se comprueba dentro de transacción para evitar carreras.
     */
    public void eliminarAcuerdo(int acuerdoId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);
            try {
                int[] ids = acuerdoDAO.buscarProveedorYProducto(conexion, acuerdoId);
                if (ids == null) {
                    throw new IllegalArgumentException("No existe un acuerdo con ese id.");
                }
                int proveedorId = ids[0];
                int productoId = ids[1];

                // Bloqueamos las filas relacionadas para que dos borrados simultáneos no dejen aislado.
                bloquearFila(conexion, "SELECT id FROM proveedor WHERE id = ? FOR UPDATE", proveedorId);
                bloquearFila(conexion, "SELECT id FROM producto WHERE id = ? FOR UPDATE", productoId);

                if (acuerdoDAO.contarPorProveedor(conexion, proveedorId) <= 1) {
                    throw new IllegalStateException("No se puede eliminar el último acuerdo del proveedor.");
                }
                if (acuerdoDAO.contarPorProducto(conexion, productoId) <= 1) {
                    throw new IllegalStateException("No se puede eliminar el último acuerdo del producto.");
                }

                acuerdoDAO.eliminar(conexion, acuerdoId);
                conexion.commit();
            } catch (Exception e) {
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /** HU-40: actualiza condiciones del acuerdo. */
    public void actualizarAcuerdo(int acuerdoId, String referenciaProveedor,
                                  BigDecimal precioCompra, int plazoEntregaDias) throws SQLException {
        validarAcuerdo(referenciaProveedor, precioCompra, plazoEntregaDias);
        try (Connection conexion = ConexionMySQL.getConnection()) {
            int filas = acuerdoDAO.actualizar(conexion, acuerdoId, referenciaProveedor.trim(), precioCompra, plazoEntregaDias);
            if (filas == 0) {
                throw new IllegalArgumentException("No existe un acuerdo con ese id.");
            }
        }
    }

    private void bloquearFila(Connection conexion, String sql, int id) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("No existe el registro a bloquear (id=" + id + ").");
                }
            }
        }
    }

    private void validarAcuerdo(String referenciaProveedor, BigDecimal precioCompra, int plazoEntregaDias) {
        if (referenciaProveedor == null || referenciaProveedor.isBlank()) {
            throw new IllegalArgumentException("La referencia del proveedor es obligatoria.");
        }
        if (precioCompra == null || precioCompra.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio de compra debe ser mayor que cero.");
        }
        if (plazoEntregaDias <= 0) {
            throw new IllegalArgumentException("El plazo de entrega debe ser mayor que cero.");
        }
    }

    private String textoOpcional(String texto) {
        if (texto == null || texto.isBlank()) return null;
        return texto.trim();
    }
}
