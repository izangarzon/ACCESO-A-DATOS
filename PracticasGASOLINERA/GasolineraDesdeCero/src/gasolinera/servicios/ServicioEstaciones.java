package gasolinera.servicios;

import gasolinera.dominio.ConfiguracionFacturacion;
import gasolinera.dominio.Estacion;
import gasolinera.dominio.EstadoServicio;
import gasolinera.dominio.Surtidor;
import gasolinera.dominio.TipoCombustible;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.ConfiguracionFacturacionDAO;
import gasolinera.persistencia.EstacionDAO;
import gasolinera.persistencia.SurtidorDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Servicio de estaciones: aplica reglas de negocio y controla transacciones.
 *
 * ¿Por qué la transacción está aquí y no en el DAO?
 * Porque el alta de estación necesita 3 INSERT en 3 tablas distintas.
 * Si fallara el tercero, hay que deshacer los dos primeros. El servicio
 * coordina los DAO y decide cuándo hacer commit o rollback.
 */
public class ServicioEstaciones {

    private final EstacionDAO estacionDAO;
    private final ConfiguracionFacturacionDAO configuracionDAO;
    private final SurtidorDAO surtidorDAO;

    public ServicioEstaciones() {
        this.estacionDAO = new EstacionDAO();
        this.configuracionDAO = new ConfiguracionFacturacionDAO();
        this.surtidorDAO = new SurtidorDAO();
    }

    /**
     * Alta conjunta (HU-09): crea estación + ficha + primer surtidor.
     *
     * Si cualquier paso falla, se hace rollback y no queda nada a medias.
     * Ejemplo de fallo: código de estación repetido, o número de surtidor inválido.
     */
    public Estacion altaEstacionCompleta(String codigoEstacion, String nombre, String direccion,
                                         String telefono, LocalDate fechaApertura,
                                         String codigoConfiguracion, String serieTickets,
                                         int siguienteNumero, String textoPie,
                                         String codigoEquipo, int numeroVisible,
                                         TipoCombustible tipoCombustible,
                                         EstadoServicio estadoServicio) throws SQLException {

        // Abrimos una conexión nueva para esta operación.
        // try-with-resources la cierra siempre al terminar.
        try (Connection conexion = ConexionMySQL.getConnection()) {
            // Desactivamos autoCommit: a partir de aquí los cambios no se guardan
            // hasta que llamemos a commit(). Así los 3 INSERT van juntos.
            conexion.setAutoCommit(false);

            try {
                // 1) Insertar estación y obtener su id técnico generado por MySQL.
                int estacionId = estacionDAO.insertar(conexion, codigoEstacion, nombre, direccion,
                        telefono, fechaApertura);

                // Construimos el objeto de dominio con el id real.
                Estacion estacion = new Estacion(estacionId, codigoEstacion, nombre, direccion,
                        telefono, fechaApertura);

                // 2) Insertar la ficha de facturación asociada a esa estación.
                int configId = configuracionDAO.insertar(conexion, estacionId, codigoConfiguracion,
                        serieTickets, siguienteNumero, textoPie);

                ConfiguracionFacturacion configuracion = new ConfiguracionFacturacion(
                        configId, codigoConfiguracion, estacion, serieTickets, siguienteNumero, textoPie);
                estacion.configurarFacturacion(configuracion);

                // 3) Insertar el primer surtidor. La estación no puede quedar sin surtidor.
                int surtidorId = surtidorDAO.insertar(conexion, estacionId, codigoEquipo,
                        numeroVisible, tipoCombustible, estadoServicio);

                Surtidor surtidor = new Surtidor(surtidorId, estacion, codigoEquipo, numeroVisible,
                        tipoCombustible, estadoServicio);
                estacion.agregarSurtidor(surtidor);

                // Si llegamos aquí, los 3 INSERT han ido bien: confirmamos.
                conexion.commit();
                return estacion;

            } catch (Exception e) {
                // Si algo falla, deshacemos todos los cambios de esta conexión.
                // Ejemplo: si falla el surtidor, también se deshace la estación y la ficha.
                conexion.rollback();
                throw e;
            } finally {
                // Dejamos la conexión en su estado normal por si se reutilizara.
                conexion.setAutoCommit(true);
            }
        }
    }

    /**
     * Lista estaciones con su ficha y sus surtidores (HU-10).
     * Operación de lectura: no necesita transacción de varios pasos.
     */
    public List<Estacion> listarEstaciones() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            List<Estacion> estaciones = estacionDAO.listarTodas(conexion);

            // Cargamos la ficha y los surtidores de cada estación.
            // Para este tamaño de práctica es sencillo y fácil de entender.
            for (Estacion estacion : estaciones) {
                ConfiguracionFacturacion configuracion = configuracionDAO.buscarPorEstacion(conexion, estacion);
                if (configuracion != null) {
                    estacion.configurarFacturacion(configuracion);
                }

                List<Surtidor> surtidores = surtidorDAO.listarPorEstacion(conexion, estacion);
                for (Surtidor surtidor : surtidores) {
                    estacion.agregarSurtidor(surtidor);
                }
            }

            return estaciones;
        }
    }

    /**
     * Devuelve una estación concreta con su ficha y sus surtidores.
     * Se usa desde el menú antes de editar, borrar o cambiar estados.
     */
    public Estacion buscarEstacionCompleta(int estacionId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Estacion estacion = estacionDAO.buscarPorId(conexion, estacionId);
            if (estacion == null) {
                return null;
            }

            ConfiguracionFacturacion configuracion = configuracionDAO.buscarPorEstacion(conexion, estacion);
            if (configuracion != null) {
                estacion.configurarFacturacion(configuracion);
            }

            for (Surtidor surtidor : surtidorDAO.listarPorEstacion(conexion, estacion)) {
                estacion.agregarSurtidor(surtidor);
            }

            return estacion;
        }
    }

    /** Añade un surtidor a una estación que ya existe (HU-11). */
    public Surtidor anadirSurtidor(int estacionId, String codigoEquipo, int numeroVisible,
                                   TipoCombustible tipoCombustible,
                                   EstadoServicio estadoServicio) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Estacion estacion = estacionDAO.buscarPorId(conexion, estacionId);
            if (estacion == null) {
                throw new IllegalArgumentException("No existe una estación con ese id.");
            }

            // Control amigable en Java. MySQL además tiene UNIQUE para no repetir
            // código de equipo ni número visible dentro de la estación.
            for (Surtidor existente : surtidorDAO.listarPorEstacion(conexion, estacion)) {
                if (existente.getCodigoEquipo().equals(codigoEquipo)) {
                    throw new IllegalArgumentException("Ya existe un surtidor con ese código de equipo.");
                }
                if (existente.getNumeroVisible() == numeroVisible) {
                    throw new IllegalArgumentException("Ya existe un surtidor con ese número visible en la estación.");
                }
            }

            int surtidorId = surtidorDAO.insertar(conexion, estacionId, codigoEquipo, numeroVisible,
                    tipoCombustible, estadoServicio);
            return new Surtidor(surtidorId, estacion, codigoEquipo, numeroVisible,
                    tipoCombustible, estadoServicio);
        }
    }

    /**
     * Edita estación y ficha a la vez (HU-12 y HU-14).
     * Si la estación no tiene ficha, se rechaza: el alta conjunta es la única
     * forma prevista de crearla, así no puede quedar una ficha independiente.
     */
    public void editarEstacion(int estacionId, String nombre, String direccion, String telefono,
                               LocalDate fechaApertura, String serieTickets, int siguienteNumero,
                               String textoPie) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);

            try {
                Estacion estacion = estacionDAO.buscarPorId(conexion, estacionId);
                if (estacion == null) {
                    throw new IllegalArgumentException("No existe una estación con ese id.");
                }

                ConfiguracionFacturacion configuracion = configuracionDAO.buscarPorEstacion(conexion, estacion);
                if (configuracion == null) {
                    throw new IllegalStateException("La estación no tiene ficha de facturación.");
                }

                // Usamos los setters del dominio para validar antes de tocar MySQL.
                estacion.setNombre(nombre);
                estacion.setDireccion(direccion);
                estacion.setTelefono(telefono);
                estacion.setFechaApertura(fechaApertura);
                configuracion.setSerieTickets(serieTickets);
                configuracion.setSiguienteNumero(siguienteNumero);
                configuracion.setTextoPie(textoPie);

                estacionDAO.actualizar(conexion, estacionId, nombre, direccion, telefono, fechaApertura);
                configuracionDAO.actualizarPorEstacion(conexion, estacionId, serieTickets,
                        siguienteNumero, textoPie);

                conexion.commit();
            } catch (Exception e) {
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /**
     * Da de baja un surtidor sin dejar la estación sin ninguno (HU-13).
     * El conteo se hace dentro de la transacción para que dos bajas a la vez
     * no puedan eliminar los dos últimos surtidores.
     */
    public void bajaSurtidor(int estacionId, int surtidorId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);

            try {
                // FOR UPDATE: mientras esta transacción esté abierta, otra no puede
                // contar/borrar surtidores de esta misma estación. Así no se pueden
                // eliminar los dos últimos en dos ejecuciones simultáneas.
                estacionDAO.bloquearPorId(conexion, estacionId);

                Estacion estacion = estacionDAO.buscarPorId(conexion, estacionId);
                if (estacion == null) {
                    throw new IllegalArgumentException("No existe una estación con ese id.");
                }

                Surtidor surtidor = surtidorDAO.buscarPorId(conexion, estacion, surtidorId);
                if (surtidor == null) {
                    throw new IllegalArgumentException("Ese surtidor no pertenece a la estación elegida.");
                }

                int cantidad = surtidorDAO.contarPorEstacion(conexion, estacionId);
                if (cantidad <= 1) {
                    throw new IllegalStateException("La estación debe conservar al menos un surtidor.");
                }

                surtidorDAO.eliminar(conexion, estacionId, surtidorId);
                conexion.commit();
            } catch (Exception e) {
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /** Cambia el estado de servicio de un surtidor (HU-15). */
    public void cambiarEstadoSurtidor(int estacionId, int surtidorId,
                                      EstadoServicio estadoServicio) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Estacion estacion = estacionDAO.buscarPorId(conexion, estacionId);
            if (estacion == null) {
                throw new IllegalArgumentException("No existe una estación con ese id.");
            }

            Surtidor surtidor = surtidorDAO.buscarPorId(conexion, estacion, surtidorId);
            if (surtidor == null) {
                throw new IllegalArgumentException("Ese surtidor no pertenece a la estación elegida.");
            }

            surtidor.setEstadoServicio(estadoServicio);
            surtidorDAO.cambiarEstado(conexion, estacionId, surtidorId, estadoServicio);
        }
    }
}
