package gasolinera.servicios;

import gasolinera.dominio.AsignacionFuncion;
import gasolinera.dominio.CondicionCajero;
import gasolinera.dominio.CondicionExpendedor;
import gasolinera.dominio.CondicionFuncion;
import gasolinera.dominio.CondicionJefeEstacion;
import gasolinera.dominio.CondicionResponsableTienda;
import gasolinera.dominio.Empleado;
import gasolinera.dominio.Funcion;
import gasolinera.dominio.TipoFuncion;
import gasolinera.persistencia.AsignacionFuncionDAO;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.EmpleadoDAO;
import gasolinera.persistencia.EstacionDAO;
import gasolinera.persistencia.FuncionDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Servicio de personal (HU-16 a HU-23).
 *
 * Reglas aplicadas:
 * - Alta de empleado con estación actual y al menos un medio de contacto.
 * - Funciones con periodos; no se permite solapar dos periodos de la misma función.
 * - Cambiar de estación no reescribe ventas antiguas (HU-20).
 * - Un supervisor como máximo y sin ciclos, ni siquiera indirectos (HU-21).
 */
public class ServicioPersonal {

    private final EmpleadoDAO empleadoDAO;
    private final FuncionDAO funcionDAO;
    private final AsignacionFuncionDAO asignacionDAO;
    private final EstacionDAO estacionDAO;

    public ServicioPersonal() {
        this.empleadoDAO = new EmpleadoDAO();
        this.funcionDAO = new FuncionDAO();
        this.asignacionDAO = new AsignacionFuncionDAO();
        this.estacionDAO = new EstacionDAO();
    }

    /** HU-16 y HU-23: alta de empleado; puede crearse sin ninguna función asignada. */
    public Empleado altaEmpleado(String codigo, String dni, String nombre, String telefono,
                                 String email, LocalDate fechaIncorporacion,
                                 int estacionId) throws SQLException {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código del empleado es obligatorio.");
        }
        if (dni == null || dni.isBlank()) {
            throw new IllegalArgumentException("El DNI del empleado es obligatorio.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del empleado es obligatorio.");
        }
        String tel = textoOpcional(telefono);
        String mail = textoOpcional(email);
        if (tel == null && mail == null) {
            throw new IllegalArgumentException("Debe informarse al menos un medio de contacto.");
        }
        if (fechaIncorporacion == null) {
            throw new IllegalArgumentException("La fecha de incorporación es obligatoria.");
        }

        try (Connection conexion = ConexionMySQL.getConnection()) {
            if (empleadoDAO.existeCodigo(conexion, codigo.trim())) {
                throw new IllegalArgumentException("Ya existe un empleado con ese código.");
            }
            if (empleadoDAO.existeDni(conexion, dni.trim())) {
                throw new IllegalArgumentException("Ya existe un empleado con ese DNI.");
            }
            if (estacionDAO.buscarPorId(conexion, estacionId) == null) {
                throw new IllegalArgumentException("No existe una estación con ese id.");
            }

            int id = empleadoDAO.insertar(conexion, codigo.trim(), dni.trim(), nombre.trim(),
                    tel, mail, fechaIncorporacion, estacionId);
            // Se construye con el id real de MySQL y con la estación leída de BD.
            return empleadoDAO.buscarPorId(conexion, id);
        }
    }

    /**
     * HU-17, HU-19 y HU-45 de personal: asignar un periodo de función.
     *
     * Según el tipo de función se usa una condición distinta. Los parámetros que
     * no corresponden a ese tipo se pasan como null y se ignoran.
     *
     * Si falla cualquier cosa (solape, dato inválido), se hace rollback y no
     * queda ni el periodo ni su condición a medias.
     */
    public AsignacionFuncion asignarFuncion(int empleadoId, int funcionId, TipoFuncion tipo,
                                            BigDecimal limiteDevoluciones,
                                            String numeroAcreditacion,
                                            LocalDate caducidadAcreditacion,
                                            BigDecimal presupuestoCompras,
                                            Integer nivelAutorizacion,
                                            LocalDateTime desde,
                                            LocalDateTime hasta) throws SQLException {
        validarPeriodo(desde, hasta);
        validarCondicion(tipo, limiteDevoluciones, numeroAcreditacion, caducidadAcreditacion,
                presupuestoCompras, nivelAutorizacion);

        try (Connection conexion = ConexionMySQL.getConnection()) {
            conexion.setAutoCommit(false);
            try {
                Empleado empleado = empleadoDAO.buscarPorId(conexion, empleadoId);
                if (empleado == null) {
                    throw new IllegalArgumentException("No existe un empleado con ese id.");
                }
                Funcion funcion = funcionDAO.buscarPorId(conexion, funcionId);
                if (funcion == null) {
                    throw new IllegalArgumentException("No existe una función con ese id.");
                }
                if (funcion.getTipo() != tipo) {
                    throw new IllegalArgumentException("El tipo elegido no coincide con la función.");
                }
                if (asignacionDAO.existeSolape(conexion, empleadoId, funcionId, desde, hasta)) {
                    throw new IllegalArgumentException(
                            "Ya hay un periodo de esa misma función solapado con estas fechas.");
                }

                int asignacionId = asignacionDAO.insertar(conexion, empleadoId, funcionId, desde, hasta);
                int condicionId = asignacionDAO.insertarCondicion(conexion, asignacionId, tipo,
                        limiteDevoluciones, numeroAcreditacion, caducidadAcreditacion,
                        presupuestoCompras, nivelAutorizacion);

                CondicionFuncion condicion = construirCondicion(condicionId, tipo,
                        limiteDevoluciones, numeroAcreditacion, caducidadAcreditacion,
                        presupuestoCompras, nivelAutorizacion);

                conexion.commit();
                // El constructor de AsignacionFuncion vuelve a validar el periodo
                // y la correspondencia entre función y condición.
                return new AsignacionFuncion(asignacionId, empleado, funcion, condicion, desde, hasta);
            } catch (Exception e) {
                conexion.rollback();
                throw e;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }

    /** HU-18: cierra el periodo; el registro sigue en el historial. */
    public void finalizarFuncion(int asignacionId, LocalDateTime fechaFin) throws SQLException {
        if (fechaFin == null) {
            throw new IllegalArgumentException("La fecha de fin es obligatoria.");
        }
        try (Connection conexion = ConexionMySQL.getConnection()) {
            LocalDateTime desde = asignacionDAO.buscarDesde(conexion, asignacionId);
            if (desde == null) {
                throw new IllegalArgumentException("No existe una asignación con ese id.");
            }
            if (!fechaFin.isAfter(desde)) {
                throw new IllegalArgumentException("La fecha de fin debe ser posterior a la de inicio.");
            }
            int filas = asignacionDAO.finalizar(conexion, asignacionId, fechaFin);
            if (filas == 0) {
                throw new IllegalStateException("Ese periodo ya estaba cerrado.");
            }
        }
    }

    /**
     * HU-20: cambia la estación ACTUAL del empleado.
     * No se actualiza ninguna venta: cada venta guarda su propia estación.
     */
    public void cambiarEstacion(int empleadoId, int estacionId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            if (empleadoDAO.buscarPorId(conexion, empleadoId) == null) {
                throw new IllegalArgumentException("No existe un empleado con ese id.");
            }
            if (estacionDAO.buscarPorId(conexion, estacionId) == null) {
                throw new IllegalArgumentException("No existe una estación con ese id.");
            }
            int filas = empleadoDAO.actualizarEstacion(conexion, empleadoId, estacionId);
            if (filas == 0) {
                throw new SQLException("No se pudo cambiar la estación del empleado.");
            }
        }
    }

    /**
     * HU-21: asigna (o quita) el supervisor.
     * Se recorre la cadena de supervisores para rechazar ciclos indirectos.
     */
    public void asignarSupervisor(int empleadoId, Integer supervisorId) throws SQLException {
        if (supervisorId != null && supervisorId == empleadoId) {
            throw new IllegalArgumentException("Un empleado no puede supervisarse a sí mismo.");
        }
        try (Connection conexion = ConexionMySQL.getConnection()) {
            if (empleadoDAO.buscarPorId(conexion, empleadoId) == null) {
                throw new IllegalArgumentException("No existe un empleado con ese id.");
            }
            if (supervisorId != null) {
                if (empleadoDAO.buscarPorId(conexion, supervisorId) == null) {
                    throw new IllegalArgumentException("No existe un supervisor con ese id.");
                }

                // Subimos por la cadena: si aparece el empleado, habría ciclo.
                int actual = supervisorId;
                int pasos = 0;
                while (actual != 0 && pasos < 100) {
                    if (actual == empleadoId) {
                        throw new IllegalArgumentException("La supervisión crearía un ciclo.");
                    }
                    Empleado actualEmpleado = empleadoDAO.buscarPorId(conexion, actual);
                    if (actualEmpleado == null || actualEmpleado.getSupervisor() == null) {
                        break;
                    }
                    actual = actualEmpleado.getSupervisor().getId();
                    pasos++;
                }
                if (pasos >= 100) {
                    throw new IllegalStateException("La cadena de supervisión parece tener un ciclo anterior.");
                }
            }

            int filas = empleadoDAO.actualizarSupervisor(conexion, empleadoId, supervisorId);
            if (filas == 0) {
                throw new SQLException("No se pudo actualizar el supervisor.");
            }
        }
    }

    /** Listados para el menú. Cada método abre y cierra su conexión. */
    public List<Empleado> listarEmpleados() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return empleadoDAO.listarTodos(conexion);
        }
    }

    public List<Funcion> listarFunciones() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return funcionDAO.listarTodas(conexion);
        }
    }

    public List<String> listarAsignaciones() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return asignacionDAO.listarResumidos(conexion);
        }
    }

    public List<String> listarHistorial(int empleadoId) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return asignacionDAO.listarPorEmpleado(conexion, empleadoId);
        }
    }

    /** HU-22: dos listados distintos en un mismo resultado. */
    public List<String> listarSupervision() throws SQLException {
        List<String> filas = new ArrayList<String>();
        try (Connection conexion = ConexionMySQL.getConnection()) {
            filas.add("Empleados sin supervisor:");
            List<String> sinSupervisor = empleadoDAO.listarSinSupervisor(conexion);
            filas.addAll(sinSupervisor.isEmpty() ? List.of("  (ninguno)") : sinSupervisor);

            filas.add("Supervisores con varios empleados a cargo:");
            List<String> conVarios = empleadoDAO.listarSupervisoresConVarios(conexion);
            filas.addAll(conVarios.isEmpty() ? List.of("  (ninguno)") : conVarios);
        }
        return filas;
    }

    /** HU-23: empleados que pueden existir temporalmente sin función vigente. */
    public List<String> listarSinFuncionActiva() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return empleadoDAO.listarSinFuncionActiva(conexion);
        }
    }

    private void validarPeriodo(LocalDateTime desde, LocalDateTime hasta) {
        if (desde == null) {
            throw new IllegalArgumentException("La fecha de inicio del periodo es obligatoria.");
        }
        if (hasta != null && !hasta.isAfter(desde)) {
            throw new IllegalArgumentException("La fecha de fin debe ser posterior a la de inicio.");
        }
    }

    private void validarCondicion(TipoFuncion tipo, BigDecimal limiteDevoluciones,
                                  String numeroAcreditacion, LocalDate caducidadAcreditacion,
                                  BigDecimal presupuestoCompras, Integer nivelAutorizacion) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de función es obligatorio.");
        }
        switch (tipo) {
            case CAJERO:
                if (limiteDevoluciones == null || limiteDevoluciones.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("El límite de devoluciones debe ser mayor que cero.");
                }
                break;
            case EXPENDEDOR:
                if (numeroAcreditacion == null || numeroAcreditacion.isBlank()) {
                    throw new IllegalArgumentException("El número de acreditación es obligatorio.");
                }
                if (caducidadAcreditacion == null) {
                    throw new IllegalArgumentException("La caducidad de la acreditación es obligatoria.");
                }
                break;
            case RESPONSABLE_TIENDA:
                if (presupuestoCompras == null || presupuestoCompras.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalArgumentException("El presupuesto no puede ser negativo.");
                }
                break;
            case JEFE_ESTACION:
                if (nivelAutorizacion == null || nivelAutorizacion <= 0) {
                    throw new IllegalArgumentException("El nivel de autorización debe ser mayor que cero.");
                }
                break;
            default:
                throw new IllegalArgumentException("Tipo de función no reconocido.");
        }
    }

    /** Construye la condición con el id REAL generado por MySQL. */
    private CondicionFuncion construirCondicion(int condicionId, TipoFuncion tipo,
                                                BigDecimal limiteDevoluciones,
                                                String numeroAcreditacion,
                                                LocalDate caducidadAcreditacion,
                                                BigDecimal presupuestoCompras,
                                                Integer nivelAutorizacion) {
        switch (tipo) {
            case CAJERO:
                return new CondicionCajero(condicionId, limiteDevoluciones);
            case EXPENDEDOR:
                return new CondicionExpendedor(condicionId, numeroAcreditacion.trim(), caducidadAcreditacion);
            case RESPONSABLE_TIENDA:
                return new CondicionResponsableTienda(condicionId, presupuestoCompras);
            case JEFE_ESTACION:
                return new CondicionJefeEstacion(condicionId, nivelAutorizacion);
            default:
                throw new IllegalArgumentException("Tipo de función no reconocido.");
        }
    }

    private String textoOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}
