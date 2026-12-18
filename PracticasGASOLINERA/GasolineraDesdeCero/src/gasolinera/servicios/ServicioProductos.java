package gasolinera.servicios;

import gasolinera.dominio.CambioPrecio;
import gasolinera.dominio.EstadoProducto;
import gasolinera.dominio.Producto;
import gasolinera.dominio.ProductoEnvasado;
import gasolinera.dominio.ProductoGranel;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.HistorialPrecioDAO;
import gasolinera.persistencia.ProductoDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Servicio de productos (HU-30 a HU-35).
 *
 * Aplica validaciones sencillas y usa los DAO para hablar con MySQL.
 * El historial de precios NO se inserta desde Java: lo genera el trigger.
 */
public class ServicioProductos {

    private final ProductoDAO productoDAO;
    private final HistorialPrecioDAO historialDAO;

    public ServicioProductos() {
        this.productoDAO = new ProductoDAO();
        this.historialDAO = new HistorialPrecioDAO();
    }

    /** Alta de producto envasado (HU-30). */
    public Producto altaProductoEnvasado(String referencia, String descripcion, BigDecimal precioVenta,
                                         String formatoEnvase) throws SQLException {
        validarDatosComunes(referencia, descripcion, precioVenta);
        if (formatoEnvase == null || formatoEnvase.isBlank()) {
            throw new IllegalArgumentException("El formato del envase es obligatorio.");
        }

        try (Connection conexion = ConexionMySQL.getConnection()) {
            comprobarReferenciaLibre(conexion, referencia.trim());

            int id = productoDAO.insertar(conexion, referencia.trim(), descripcion.trim(), precioVenta,
                    EstadoProducto.ACTIVO, "ENVASADO", formatoEnvase.trim(), null);

            return new ProductoEnvasado(id, referencia.trim(), descripcion.trim(), precioVenta,
                    EstadoProducto.ACTIVO, formatoEnvase.trim());
        }
    }

    /** Alta de producto a granel (HU-30). */
    public Producto altaProductoGranel(String referencia, String descripcion, BigDecimal precioVenta,
                                       int precisionPesada) throws SQLException {
        validarDatosComunes(referencia, descripcion, precioVenta);
        if (precisionPesada < 1 || precisionPesada > 3) {
            throw new IllegalArgumentException("La precisión de pesada debe estar entre 1 y 3.");
        }

        try (Connection conexion = ConexionMySQL.getConnection()) {
            comprobarReferenciaLibre(conexion, referencia.trim());

            int id = productoDAO.insertar(conexion, referencia.trim(), descripcion.trim(), precioVenta,
                    EstadoProducto.ACTIVO, "GRANEL", null, precisionPesada);

            return new ProductoGranel(id, referencia.trim(), descripcion.trim(), precioVenta,
                    EstadoProducto.ACTIVO, precisionPesada);
        }
    }

    /** Lista el catálogo completo (HU-33). */
    public List<Producto> listarProductos() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return productoDAO.listarTodos(conexion);
        }
    }

    /**
     * Cambia el precio vigente (HU-32).
     * Si el precio es el mismo, avisamos y no hacemos UPDATE: así no se genera
     * una entrada falsa en el historial.
     */
    public void cambiarPrecio(int productoId, BigDecimal precioNuevo) throws SQLException {
        if (precioNuevo == null || precioNuevo.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        }

        try (Connection conexion = ConexionMySQL.getConnection()) {
            Producto producto = productoDAO.buscarPorId(conexion, productoId);
            if (producto == null) {
                throw new IllegalArgumentException("No existe un producto con ese id.");
            }

            if (producto.getPrecioVenta().compareTo(precioNuevo) == 0) {
                throw new IllegalArgumentException("El precio nuevo es igual al actual: no hay cambio que registrar.");
            }

            // Solo actualizamos precio_venta. El trigger guarda el historial.
            productoDAO.actualizarPrecio(conexion, productoId, precioNuevo);
        }
    }

    /** Retira un producto del catálogo activo (HU-34). No se borra. */
    public void retirarProducto(int productoId) throws SQLException {
        cambiarEstado(productoId, EstadoProducto.RETIRADO);
    }

    /** Reactiva un producto retirado. Útil si se retira por error. */
    public void reactivarProducto(int productoId) throws SQLException {
        cambiarEstado(productoId, EstadoProducto.ACTIVO);
    }

    private void cambiarEstado(int productoId, EstadoProducto estado) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Producto producto = productoDAO.buscarPorId(conexion, productoId);
            if (producto == null) {
                throw new IllegalArgumentException("No existe un producto con ese id.");
            }
            productoDAO.cambiarEstado(conexion, productoId, estado);
        }
    }

    /**
     * Consulta el historial de precios de un producto (HU-35).
     * Devuelve también el producto para mostrar su referencia en el menú.
     */
    public List<CambioPrecio> consultarHistorial(int productoId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Producto producto = productoDAO.buscarPorId(conexion, productoId);
            if (producto == null) {
                throw new IllegalArgumentException("No existe un producto con ese id.");
            }
            return historialDAO.listarPorProducto(conexion, producto);
        }
    }

    /** Busca un producto para usarlo en el menú (por ejemplo HU-31). */
    public Producto buscarProducto(int productoId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return productoDAO.buscarPorId(conexion, productoId);
        }
    }

    private void validarDatosComunes(String referencia, String descripcion, BigDecimal precioVenta) {
        if (referencia == null || referencia.isBlank()) {
            throw new IllegalArgumentException("La referencia es obligatoria.");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción es obligatoria.");
        }
        if (precioVenta == null || precioVenta.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio de venta debe ser mayor que cero.");
        }
    }

    private void comprobarReferenciaLibre(Connection conexion, String referencia) throws SQLException {
        if (productoDAO.existeReferencia(conexion, referencia)) {
            throw new IllegalArgumentException("Ya existe un producto con esa referencia.");
        }
    }
}
