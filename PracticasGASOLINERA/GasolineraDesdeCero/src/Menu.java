import gasolinera.dominio.AsignacionFuncion;
import gasolinera.dominio.Campania;
import gasolinera.dominio.ConfiguracionFacturacion;
import gasolinera.dominio.Empleado;
import gasolinera.dominio.Estacion;
import gasolinera.dominio.EstadoServicio;
import gasolinera.dominio.Funcion;
import gasolinera.dominio.Incidencia;
import gasolinera.dominio.MedioPago;
import gasolinera.dominio.Producto;
import gasolinera.dominio.Surtidor;
import gasolinera.dominio.TarjetaFidelizacion;
import gasolinera.dominio.TipoCombustible;
import gasolinera.dominio.TipoFuncion;
import gasolinera.dominio.Venta;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.PrepararBD;
import gasolinera.servicios.ServicioCampanias;
import gasolinera.servicios.ServicioClientes;
import gasolinera.servicios.ServicioDevoluciones;
import gasolinera.servicios.ServicioEstaciones;
import gasolinera.servicios.ServicioIncidencias;
import gasolinera.servicios.ServicioPersonal;
import gasolinera.servicios.ServicioProductos;
import gasolinera.servicios.ServicioProveedores;
import gasolinera.servicios.ServicioVentas;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Menú de terminal de la Fase 2.
 *
 * IMPORTANTE:
 * - Este menú permite hacer operaciones sin escribir SQL a mano.
 * - Conserva el acceso a la parte antigua de clientes/pagos (CSV/JSON).
 * - No modifica Git ni borra datos antiguos.
 *
 * Antes de usar las opciones MySQL, configura las variables de entorno:
 *   GASOLINERA_MYSQL_URL
 *   GASOLINERA_MYSQL_USER
 *   GASOLINERA_MYSQL_PASSWORD
 *
 * Si una opción MySQL falla, el menú muestra el error y vuelve a salir.
 */
public class Menu {

    private final Scanner sc;
    private final ServicioEstaciones servicioEstaciones;
    private final ServicioClientes servicioClientes;
    private final ServicioProductos servicioProductos;
    private final ServicioProveedores servicioProveedores;
    private final ServicioCampanias servicioCampanias;
    private final ServicioPersonal servicioPersonal;
    private final ServicioVentas servicioVentas;
    private final ServicioDevoluciones servicioDevoluciones;
    private final ServicioIncidencias servicioIncidencias;
    private final Gasolinera gasolinera;

    public Menu(Scanner sc, Gasolinera gasolinera) {
        this.sc = sc;
        this.gasolinera = gasolinera;
        this.servicioEstaciones = new ServicioEstaciones();
        this.servicioClientes = new ServicioClientes();
        this.servicioProductos = new ServicioProductos();
        this.servicioProveedores = new ServicioProveedores();
        this.servicioCampanias = new ServicioCampanias();
        this.servicioPersonal = new ServicioPersonal();
        this.servicioVentas = new ServicioVentas();
        this.servicioDevoluciones = new ServicioDevoluciones();
        this.servicioIncidencias = new ServicioIncidencias();
    }

    /** Bucle principal del menú (HU-01 y HU-02). */
    public void mostrar() {
        int opcion = -1;

        while (opcion != 0) {
            System.out.println("\n===== GASOLINERA (FASE 2) =====");
            System.out.println("1. Alta de estación completa (MySQL)");
            System.out.println("2. Listar estaciones (MySQL)");
            System.out.println("3. Preparar base de datos de pruebas (MySQL)");
            System.out.println("4. Ver configuración MySQL");
            System.out.println("5. Añadir surtidor a una estación");
            System.out.println("6. Editar estación y ficha");
            System.out.println("7. Dar de baja un surtidor (nunca el último)");
            System.out.println("8. Cambiar estado de un surtidor");
            System.out.println("9. Alta de cliente (MySQL)");
            System.out.println("10. Listar clientes y tarjetas (MySQL)");
            System.out.println("11. Alta de tarjeta libre (MySQL)");
            System.out.println("12. Asignar tarjeta a cliente (MySQL)");
            System.out.println("13. Productos (MySQL)");
            System.out.println("14. Proveedores y acuerdos (MySQL)");
            System.out.println("15. Campañas (MySQL)");
            System.out.println("16. Personal (MySQL)");
            System.out.println("17. Ventas y cobros (MySQL)");
            System.out.println("18. Devoluciones (MySQL)");
            System.out.println("19. Incidencias (MySQL)");
            System.out.println("20. Clientes y pagos (CSV/JSON, funcionalidad anterior)");
            System.out.println("0. Salir");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            // Cada opción se ejecuta dentro de un try para que un error no cierre la app.
            try {
                switch (opcion) {
                    case 1:
                        altaEstacion();
                        break;
                    case 2:
                        listarEstaciones();
                        break;
                    case 3:
                        prepararBaseDatos();
                        break;
                    case 4:
                        mostrarConfiguracion();
                        break;
                    case 5:
                        anadirSurtidor();
                        break;
                    case 6:
                        editarEstacion();
                        break;
                    case 7:
                        bajaSurtidor();
                        break;
                    case 8:
                        cambiarEstadoSurtidor();
                        break;
                    case 9:
                        altaClienteMysql();
                        break;
                    case 10:
                        listarClientesMysql();
                        break;
                    case 11:
                        altaTarjetaLibre();
                        break;
                    case 12:
                        asignarTarjeta();
                        break;
                    case 13:
                        menuProductos();
                        break;
                    case 14:
                        menuProveedores();
                        break;
                    case 15:
                        menuCampanias();
                        break;
                    case 16:
                        menuPersonal();
                        break;
                    case 17:
                        menuVentas();
                        break;
                    case 18:
                        menuDevoluciones();
                        break;
                    case 19:
                        menuIncidencias();
                        break;
                    case 20:
                        menuClientesPagos();
                        break;
                    case 0:
                        System.out.println("Hasta pronto.");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                // Mostramos el error y volvemos al menú (HU-02).
                mostrarError(e);
            }
        }
    }

    /**
     * HU-09: alta conjunta de estación + ficha + primer surtidor.
     * La transacción se controla en ServicioEstaciones.
     */
    private void altaEstacion() throws Exception {
        System.out.println("\n--- Alta de estación completa ---");
        System.out.println("Se crearán: estación, ficha de facturación y primer surtidor.");
        System.out.println("Si falla algún dato, no se guardará nada a medias.");

        System.out.print("Código de estación (ejemplo: E-01): ");
        String codigoEstacion = sc.nextLine();

        System.out.print("Nombre comercial: ");
        String nombre = sc.nextLine();

        System.out.print("Dirección: ");
        String direccion = sc.nextLine();

        System.out.print("Teléfono: ");
        String telefono = sc.nextLine();

        System.out.print("Fecha de apertura (AAAA-MM-DD): ");
        LocalDate fechaApertura = LocalDate.parse(sc.nextLine().trim());

        System.out.print("Código de configuración/ficha (ejemplo: CFG-01): ");
        String codigoConfiguracion = sc.nextLine();

        System.out.print("Serie de tickets (ejemplo: A): ");
        String serieTickets = sc.nextLine();

        System.out.print("Siguiente número de ticket (ejemplo: 1): ");
        int siguienteNumero = Integer.parseInt(sc.nextLine().trim());

        System.out.print("Texto al pie del ticket: ");
        String textoPie = sc.nextLine();

        System.out.print("Código de equipo del surtidor (ejemplo: SUR-001): ");
        String codigoEquipo = sc.nextLine();

        System.out.print("Número visible del surtidor (ejemplo: 1): ");
        int numeroVisible = Integer.parseInt(sc.nextLine().trim());

        TipoCombustible tipoCombustible = pedirTipoCombustible();
        EstadoServicio estadoServicio = pedirEstadoServicio();

        Estacion estacion = servicioEstaciones.altaEstacionCompleta(
                codigoEstacion, nombre, direccion, telefono, fechaApertura,
                codigoConfiguracion, serieTickets, siguienteNumero, textoPie,
                codigoEquipo, numeroVisible, tipoCombustible, estadoServicio
        );

        System.out.println("\nEstación creada correctamente.");
        mostrarEstacion(estacion);
    }

    /** HU-10: consulta de estaciones con su ficha y surtidores. */
    private void listarEstaciones() throws Exception {
        System.out.println("\n--- Listado de estaciones ---");
        List<Estacion> estaciones = servicioEstaciones.listarEstaciones();

        if (estaciones.isEmpty()) {
            System.out.println("No hay estaciones registradas.");
            return;
        }

        for (Estacion estacion : estaciones) {
            mostrarEstacion(estacion);
            System.out.println("----------------------------------------");
        }
    }

    /** HU-07: ejecuta los scripts SQL de la carpeta sql/. */
    private void prepararBaseDatos() {
        System.out.println("\n--- Preparar base de datos de pruebas ---");
        System.out.println("Se ejecutarán: sql/01_esquema.sql, sql/02_triggers.sql y sql/03_datos.sql");
        System.out.print("¿Continuar? (s/n): ");
        String respuesta = sc.nextLine().trim();

        if (!respuesta.equalsIgnoreCase("s")) {
            System.out.println("Operación cancelada.");
            return;
        }

        // Reutilizamos la utilidad PrepararBD. Se ejecuta en la carpeta actual del proyecto.
        try {
            PrepararBD.ejecutarScript(Path.of("sql", "01_esquema.sql"));
            PrepararBD.ejecutarScript(Path.of("sql", "02_triggers.sql"));
            PrepararBD.ejecutarScript(Path.of("sql", "03_datos.sql"));
            System.out.println("Base de datos preparada correctamente.");
        } catch (Exception e) {
            mostrarError(e);
            System.out.println("Comprueba que MySQL está encendido y que ejecutas desde la carpeta del proyecto.");
        }
    }

    /** Muestra la configuración sin enseñar la contraseña. */
    private void mostrarConfiguracion() {
        System.out.println("\n--- Configuración MySQL ---");
        System.out.println(ConexionMySQL.getResumenConfiguracion());
        System.out.println("Variables esperadas: GASOLINERA_MYSQL_URL, GASOLINERA_MYSQL_USER, GASOLINERA_MYSQL_PASSWORD");
        System.out.println("Si falta alguna variable, la conexión fallará con un mensaje claro (no hay credenciales por defecto en el código).");
    }

    /**
     * HU-11: añadir un surtidor a una estación existente.
     * Se elige la estación por id; después se valida que no repita código ni número.
     */
    private void anadirSurtidor() throws Exception {
        System.out.println("\n--- Añadir surtidor ---");
        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }

        System.out.print("Código de equipo del nuevo surtidor (ejemplo: SUR-002): ");
        String codigoEquipo = sc.nextLine();

        System.out.print("Número visible (ejemplo: 2): ");
        int numeroVisible = Integer.parseInt(sc.nextLine().trim());

        TipoCombustible tipoCombustible = pedirTipoCombustible();
        EstadoServicio estadoServicio = pedirEstadoServicio();

        Surtidor surtidor = servicioEstaciones.anadirSurtidor(
                estacion.getId(), codigoEquipo, numeroVisible, tipoCombustible, estadoServicio);

        System.out.println("Surtidor añadido correctamente.");
        System.out.println("  ID: " + surtidor.getId()
                + " | Código: " + surtidor.getCodigoEquipo()
                + " | Nº visible: " + surtidor.getNumeroVisible());
    }

    /**
     * HU-12 y HU-14: editar estación y ficha juntos.
     * El código de la estación y el de la ficha no se cambian: son referencias
     * de negocio y en el modelo Java son finales.
     */
    private void editarEstacion() throws Exception {
        System.out.println("\n--- Editar estación y ficha ---");
        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }
        if (estacion.getConfiguracionFacturacion() == null) {
            System.out.println("Esa estación no tiene ficha de facturación; no se puede editar.");
            return;
        }

        System.out.println("Deja en blanco un campo para conservar el valor actual.");

        String nombre = pedirTexto("Nombre [" + estacion.getNombre() + "]: ", estacion.getNombre());
        String direccion = pedirTexto("Dirección [" + estacion.getDireccion() + "]: ", estacion.getDireccion());
        String telefono = pedirTexto("Teléfono [" + estacion.getTelefono() + "]: ", estacion.getTelefono());

        String fechaActual = estacion.getFechaApertura().toString();
        String fecha = pedirTexto("Fecha apertura AAAA-MM-DD [" + fechaActual + "]: ", fechaActual);

        ConfiguracionFacturacion config = estacion.getConfiguracionFacturacion();
        String serie = pedirTexto("Serie de tickets [" + config.getSerieTickets() + "]: ", config.getSerieTickets());
        String siguiente = pedirTexto("Siguiente número [" + config.getSiguienteNumero() + "]: ",
                String.valueOf(config.getSiguienteNumero()));
        String pie = pedirTexto("Texto al pie [" + config.getTextoPie() + "]: ", config.getTextoPie());

        servicioEstaciones.editarEstacion(estacion.getId(), nombre, direccion, telefono,
                LocalDate.parse(fecha), serie, Integer.parseInt(siguiente), pie);

        System.out.println("Estación y ficha actualizadas correctamente.");
    }

    /** HU-13: baja de un surtidor, rechazando el último de la estación. */
    private void bajaSurtidor() throws Exception {
        System.out.println("\n--- Dar de baja un surtidor ---");
        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }

        Surtidor surtidor = pedirIdSurtidor(estacion);
        if (surtidor == null) {
            return;
        }

        System.out.print("¿Confirmar la baja del surtidor " + surtidor.getCodigoEquipo() + "? (s/n): ");
        if (!sc.nextLine().trim().equalsIgnoreCase("s")) {
            System.out.println("Operación cancelada.");
            return;
        }

        servicioEstaciones.bajaSurtidor(estacion.getId(), surtidor.getId());
        System.out.println("Surtidor dado de baja correctamente.");
    }

    /** HU-15: cambiar el estado de servicio de un surtidor. */
    private void cambiarEstadoSurtidor() throws Exception {
        System.out.println("\n--- Cambiar estado de un surtidor ---");
        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }

        Surtidor surtidor = pedirIdSurtidor(estacion);
        if (surtidor == null) {
            return;
        }

        System.out.println("Estado actual: " + surtidor.getEstadoServicio());
        EstadoServicio nuevoEstado = pedirEstadoServicio();

        servicioEstaciones.cambiarEstadoSurtidor(estacion.getId(), surtidor.getId(), nuevoEstado);
        System.out.println("Estado actualizado a " + nuevoEstado + ".");
    }

    /**
     * Lista estaciones y pide un id válido.
     * Devuelve null si no hay estaciones o si el id no existe.
     */
    private Estacion pedirIdEstacion() throws Exception {
        List<Estacion> estaciones = servicioEstaciones.listarEstaciones();
        if (estaciones.isEmpty()) {
            System.out.println("No hay estaciones registradas. Da de alta una primero.");
            return null;
        }

        System.out.println("Estaciones disponibles:");
        for (Estacion estacion : estaciones) {
            System.out.println("  " + estacion.getId() + " - " + estacion.getCodigo()
                    + " - " + estacion.getNombre());
        }

        System.out.print("Id de la estación: ");
        int id = Integer.parseInt(sc.nextLine().trim());

        Estacion estacion = servicioEstaciones.buscarEstacionCompleta(id);
        if (estacion == null) {
            System.out.println("No existe una estación con ese id.");
            return null;
        }
        return estacion;
    }

    /** Lista los surtidores de una estación y pide un id válido. */
    private Surtidor pedirIdSurtidor(Estacion estacion) {
        if (estacion.getSurtidores().isEmpty()) {
            System.out.println("Esa estación no tiene surtidores.");
            return null;
        }

        System.out.println("Surtidores de la estación:");
        for (Surtidor surtidor : estacion.getSurtidores()) {
            System.out.println("  " + surtidor.getId() + " - " + surtidor.getCodigoEquipo()
                    + " - Nº " + surtidor.getNumeroVisible()
                    + " - " + surtidor.getEstadoServicio());
        }

        System.out.print("Id del surtidor: ");
        int id;
        try {
            id = Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Debes introducir un número válido.");
            return null;
        }

        for (Surtidor surtidor : estacion.getSurtidores()) {
            if (surtidor.getId() == id) {
                return surtidor;
            }
        }

        System.out.println("Ese surtidor no pertenece a la estación elegida.");
        return null;
    }

    /** Lee un texto; si el usuario deja la línea vacía, mantiene el valor anterior. */
    private String pedirTexto(String mensaje, String valorActual) {
        System.out.print(mensaje);
        String texto = sc.nextLine().trim();
        return texto.isEmpty() ? valorActual : texto;
    }

    /**
     * HU-24 y HU-25: alta de cliente en MySQL.
     * Se usa el nombre completo gasolinera.dominio.Cliente porque en la raíz
     * existe otro Cliente (el de CSV/JSON de la Fase 1).
     */
    private void altaClienteMysql() throws Exception {
        System.out.println("\n--- Alta de cliente (MySQL) ---");
        System.out.println("Teléfono o email: debes informar al menos uno.");

        System.out.print("Código de cliente (ejemplo: C-001): ");
        String codigo = sc.nextLine();

        System.out.print("Nombre: ");
        String nombre = sc.nextLine();

        System.out.print("Teléfono (puede quedar vacío): ");
        String telefono = sc.nextLine();

        System.out.print("Email (puede quedar vacío): ");
        String email = sc.nextLine();

        System.out.print("Matrícula (puede quedar vacía): ");
        String matricula = sc.nextLine();

        gasolinera.dominio.Cliente cliente = servicioClientes.altaCliente(
                codigo, nombre, telefono, email, matricula);

        System.out.println("Cliente creado correctamente.");
        System.out.println("  ID: " + cliente.getId() + " | Código: " + cliente.getCodigo()
                + " | Nombre: " + cliente.getNombre());
    }

    /** HU-28: muestra clientes con tarjeta, clientes sin tarjeta y tarjetas libres. */
    private void listarClientesMysql() throws Exception {
        System.out.println("\n--- Clientes y tarjetas (MySQL) ---");
        List<gasolinera.dominio.Cliente> clientes = servicioClientes.listarClientes();

        System.out.println("Clientes con tarjeta:");
        boolean hayConTarjeta = false;
        for (gasolinera.dominio.Cliente cliente : clientes) {
            if (cliente.getTarjeta() != null) {
                hayConTarjeta = true;
                System.out.println("  " + cliente.getId() + " - " + cliente.getNombre()
                        + " -> " + cliente.getTarjeta().getResumen());
            }
        }
        if (!hayConTarjeta) {
            System.out.println("  (ninguno)");
        }

        System.out.println("Clientes sin tarjeta:");
        boolean haySinTarjeta = false;
        for (gasolinera.dominio.Cliente cliente : clientes) {
            if (cliente.getTarjeta() == null) {
                haySinTarjeta = true;
                System.out.println("  " + cliente.getId() + " - " + cliente.getCodigo()
                        + " - " + cliente.getNombre());
            }
        }
        if (!haySinTarjeta) {
            System.out.println("  (ninguno)");
        }

        System.out.println("Tarjetas sin asignar:");
        List<TarjetaFidelizacion> libres = servicioClientes.listarTarjetasLibres();
        if (libres.isEmpty()) {
            System.out.println("  (ninguna)");
        } else {
            for (TarjetaFidelizacion tarjeta : libres) {
                System.out.println("  " + tarjeta.getResumen());
            }
        }
    }

    /** HU-26: dar de alta una tarjeta aún sin titular. */
    private void altaTarjetaLibre() throws Exception {
        System.out.println("\n--- Alta de tarjeta libre (MySQL) ---");

        System.out.print("Número de tarjeta (ejemplo: T-001): ");
        String numero = sc.nextLine();

        System.out.print("Fecha de emisión (AAAA-MM-DD): ");
        LocalDate fechaEmision = LocalDate.parse(sc.nextLine().trim());

        TarjetaFidelizacion tarjeta = servicioClientes.altaTarjetaLibre(numero, fechaEmision);
        System.out.println("Tarjeta registrada sin titular: " + tarjeta.getResumen());
    }

    /** HU-27: asignar una tarjeta libre a un cliente que no tenga otra. */
    private void asignarTarjeta() throws Exception {
        System.out.println("\n--- Asignar tarjeta a cliente (MySQL) ---");

        List<gasolinera.dominio.Cliente> clientes = servicioClientes.listarClientes();
        if (clientes.isEmpty()) {
            System.out.println("No hay clientes registrados. Da de alta uno primero.");
            return;
        }
        System.out.println("Clientes:");
        for (gasolinera.dominio.Cliente cliente : clientes) {
            System.out.println("  " + cliente.getId() + " - " + cliente.getCodigo()
                    + " - " + cliente.getNombre()
                    + (cliente.getTarjeta() == null ? " (sin tarjeta)" : " (ya tiene tarjeta)"));
        }

        System.out.print("Id del cliente: ");
        int clienteId = Integer.parseInt(sc.nextLine().trim());

        List<TarjetaFidelizacion> libres = servicioClientes.listarTarjetasLibres();
        if (libres.isEmpty()) {
            System.out.println("No hay tarjetas libres. Da de alta una primero.");
            return;
        }
        System.out.println("Tarjetas libres:");
        for (TarjetaFidelizacion tarjeta : libres) {
            System.out.println("  " + tarjeta.getNumero());
        }

        System.out.print("Número de tarjeta libre: ");
        String numeroTarjeta = sc.nextLine();

        System.out.print("Fecha de asignación (AAAA-MM-DD): ");
        LocalDate fechaAsignacion = LocalDate.parse(sc.nextLine().trim());

        gasolinera.dominio.Cliente cliente = servicioClientes.asignarTarjeta(
                numeroTarjeta, clienteId, fechaAsignacion);

        System.out.println("Tarjeta asignada correctamente a " + cliente.getNombre() + ".");
    }

    /**
     * Submenú de productos (HU-30 a HU-35).
     * Se separa para no hacer el menú principal demasiado largo.
     */
    private void menuProductos() {
        int opcion = -1;

        while (opcion != 0) {
            System.out.println("\n===== PRODUCTOS (MySQL) =====");
            System.out.println("1. Alta producto");
            System.out.println("2. Listar productos");
            System.out.println("3. Cambiar precio de un producto");
            System.out.println("4. Retirar producto");
            System.out.println("5. Reactivar producto");
            System.out.println("6. Ver historial de precios");
            System.out.println("7. Comprobar cantidad según modalidad (HU-31)");
            System.out.println("0. Volver");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            try {
                switch (opcion) {
                    case 1:
                        altaProducto();
                        break;
                    case 2:
                        listarProductos();
                        break;
                    case 3:
                        cambiarPrecioProducto();
                        break;
                    case 4:
                        retirarProducto();
                        break;
                    case 5:
                        reactivarProducto();
                        break;
                    case 6:
                        verHistorialPrecios();
                        break;
                    case 7:
                        comprobarCantidadProducto();
                        break;
                    case 0:
                        System.out.println("Volviendo al menú principal...");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                mostrarError(e);
            }
        }
    }

    /** HU-30: alta de producto envasado o a granel. */
    private void altaProducto() throws Exception {
        System.out.println("\n--- Alta de producto ---");
        System.out.print("Referencia (ejemplo: P-001): ");
        String referencia = sc.nextLine();

        System.out.print("Descripción: ");
        String descripcion = sc.nextLine();

        System.out.print("Precio de venta (ejemplo: 1.50): ");
        BigDecimal precio = new BigDecimal(sc.nextLine().trim());

        System.out.println("Modalidad:");
        System.out.println("1. ENVASADO (unidades enteras)");
        System.out.println("2. GRANEL (cantidad decimal con precisión)");
        System.out.print("Elige una opción: ");
        String modalidad = sc.nextLine().trim();

        Producto producto;
        if ("1".equals(modalidad)) {
            System.out.print("Formato del envase (ejemplo: Botella 1L): ");
            String formato = sc.nextLine();
            producto = servicioProductos.altaProductoEnvasado(referencia, descripcion, precio, formato);
        } else if ("2".equals(modalidad)) {
            System.out.print("Precisión de pesada (1, 2 o 3 decimales): ");
            int precision = Integer.parseInt(sc.nextLine().trim());
            producto = servicioProductos.altaProductoGranel(referencia, descripcion, precio, precision);
        } else {
            throw new IllegalArgumentException("Modalidad no válida.");
        }

        System.out.println("Producto creado correctamente: " + producto.getReferencia()
                + " - " + producto.getDescripcion());
    }

    /** HU-33: lista el catálogo. */
    private void listarProductos() throws Exception {
        System.out.println("\n--- Catálogo de productos ---");
        List<Producto> productos = servicioProductos.listarProductos();
        if (productos.isEmpty()) {
            System.out.println("No hay productos registrados.");
            return;
        }

        for (Producto producto : productos) {
            System.out.println(producto.getId()
                    + " | " + producto.getReferencia()
                    + " | " + producto.getDescripcion()
                    + " | " + producto.getPrecioVenta() + " €"
                    + " | " + producto.getModalidad()
                    + " | " + producto.getEstado());
        }
    }

    /** HU-32: cambia el precio vigente. El historial lo crea el trigger MySQL. */
    private void cambiarPrecioProducto() throws Exception {
        System.out.println("\n--- Cambiar precio de producto ---");
        Producto producto = pedirProducto();
        if (producto == null) {
            return;
        }

        System.out.println("Precio actual: " + producto.getPrecioVenta() + " €");
        System.out.print("Nuevo precio (ejemplo: 1.75): ");
        BigDecimal nuevoPrecio = new BigDecimal(sc.nextLine().trim());

        servicioProductos.cambiarPrecio(producto.getId(), nuevoPrecio);
        System.out.println("Precio actualizado. El trigger de MySQL habrá registrado el cambio en el historial.");
        System.out.println("Si el precio era igual al anterior, Java lo rechaza para no crear un historial falso.");
    }

    /** HU-34: retirar producto sin borrarlo. */
    private void retirarProducto() throws Exception {
        System.out.println("\n--- Retirar producto ---");
        Producto producto = pedirProducto();
        if (producto == null) {
            return;
        }
        servicioProductos.retirarProducto(producto.getId());
        System.out.println("Producto retirado. No se borra para no romper ventas antiguas.");
    }

    /** Reactivar un producto retirado. */
    private void reactivarProducto() throws Exception {
        System.out.println("\n--- Reactivar producto ---");
        Producto producto = pedirProducto();
        if (producto == null) {
            return;
        }
        servicioProductos.reactivarProducto(producto.getId());
        System.out.println("Producto reactivado.");
    }

    /** HU-35: consulta historial generado por trigger. */
    private void verHistorialPrecios() throws Exception {
        System.out.println("\n--- Historial de precios ---");
        Producto producto = pedirProducto();
        if (producto == null) {
            return;
        }

        List<gasolinera.dominio.CambioPrecio> cambios = servicioProductos.consultarHistorial(producto.getId());
        if (cambios.isEmpty()) {
            System.out.println("No hay cambios de precio registrados para este producto.");
            System.out.println("(Solo aparecen cuando el precio cambia de verdad).");
            return;
        }

        for (gasolinera.dominio.CambioPrecio cambio : cambios) {
            System.out.println(cambio.getResumen());
        }
    }

    /** HU-31: prueba la validación de cantidad según la modalidad del producto. */
    private void comprobarCantidadProducto() throws Exception {
        System.out.println("\n--- Comprobar cantidad (HU-31) ---");
        Producto producto = pedirProducto();
        if (producto == null) {
            return;
        }

        System.out.print("Cantidad a probar (ejemplo: 1 o 0.750): ");
        BigDecimal cantidad = new BigDecimal(sc.nextLine().trim());

        // Este método aplica la regla de la subclase: entero en envasado,
        // decimales limitados por precisión en granel.
        producto.validarCantidad(cantidad);
        BigDecimal importe = producto.calcularImporte(cantidad);
        System.out.println("Cantidad válida. Importe calculado: " + importe + " €");
    }

    /** Pide elegir un producto por id. */
    private Producto pedirProducto() throws Exception {
        List<Producto> productos = servicioProductos.listarProductos();
        if (productos.isEmpty()) {
            System.out.println("No hay productos registrados.");
            return null;
        }

        System.out.println("Productos:");
        for (Producto producto : productos) {
            System.out.println("  " + producto.getId() + " - " + producto.getReferencia()
                    + " - " + producto.getDescripcion()
                    + " (" + producto.getPrecioVenta() + " €, " + producto.getEstado() + ")");
        }

        System.out.print("Id del producto: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        Producto producto = servicioProductos.buscarProducto(id);
        if (producto == null) {
            System.out.println("No existe un producto con ese id.");
        }
        return producto;
    }

    /** Submenú proveedores y acuerdos (HU-36 a HU-40). */
    private void menuProveedores() {
        int opcion = -1;
        while (opcion != 0) {
            System.out.println("\n===== PROVEEDORES Y ACUERDOS (MySQL) =====");
            System.out.println("1. Alta proveedor con primer acuerdo (transacción)");
            System.out.println("2. Añadir acuerdo a proveedor existente");
            System.out.println("3. Listar acuerdos");
            System.out.println("4. Actualizar acuerdo");
            System.out.println("5. Eliminar acuerdo (nunca el último)");
            System.out.println("0. Volver");
            System.out.print("\nElige una opción: ");
            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }
            try {
                switch (opcion) {
                    case 1: altaProveedorConAcuerdo(); break;
                    case 2: anadirAcuerdo(); break;
                    case 3: listarAcuerdos(); break;
                    case 4: actualizarAcuerdo(); break;
                    case 5: eliminarAcuerdo(); break;
                    case 0: System.out.println("Volviendo..."); break;
                    default: System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                mostrarError(e);
            }
        }
    }

    private void altaProveedorConAcuerdo() throws Exception {
        System.out.println("\n--- Alta proveedor + primer acuerdo ---");
        System.out.println("Si falla el acuerdo, NO se guardará el proveedor (transacción).");
        System.out.print("Código proveedor: "); String codigo = sc.nextLine();
        System.out.print("Identificación fiscal: "); String nif = sc.nextLine();
        System.out.print("Razón social: "); String razon = sc.nextLine();
        System.out.print("Teléfono (vacío si no hay): "); String tel = sc.nextLine();
        System.out.print("Email (vacío si no hay): "); String email = sc.nextLine();

        Producto producto = pedirProducto();
        if (producto == null) return;

        System.out.print("Referencia del proveedor para este producto: "); String refProv = sc.nextLine();
        System.out.print("Precio de compra (ejemplo: 0.80): "); BigDecimal precio = new BigDecimal(sc.nextLine().trim());
        System.out.print("Plazo de entrega en días: "); int plazo = Integer.parseInt(sc.nextLine().trim());

        servicioProveedores.altaProveedorConAcuerdo(codigo, nif, razon, tel, email,
                producto.getId(), refProv, precio, plazo);
        System.out.println("Proveedor y acuerdo creados correctamente.");
    }

    private void anadirAcuerdo() throws Exception {
        System.out.println("\n--- Añadir acuerdo ---");
        Integer proveedorId = pedirProveedorId();
        if (proveedorId == null) return;
        Producto producto = pedirProducto();
        if (producto == null) return;
        System.out.print("Referencia del proveedor: "); String refProv = sc.nextLine();
        System.out.print("Precio de compra: "); BigDecimal precio = new BigDecimal(sc.nextLine().trim());
        System.out.print("Plazo de entrega en días: "); int plazo = Integer.parseInt(sc.nextLine().trim());
        servicioProveedores.anadirAcuerdo(proveedorId, producto.getId(), refProv, precio, plazo);
        System.out.println("Acuerdo añadido correctamente.");
    }

    private void listarAcuerdos() throws Exception {
        System.out.println("\n--- Acuerdos de suministro ---");
        List<String> acuerdos = servicioProveedores.listarAcuerdos();
        if (acuerdos.isEmpty()) {
            System.out.println("No hay acuerdos registrados.");
            return;
        }
        for (String a : acuerdos) {
            System.out.println(a);
        }
    }

    private void actualizarAcuerdo() throws Exception {
        System.out.println("\n--- Actualizar acuerdo ---");
        listarAcuerdos();
        System.out.print("Id del acuerdo: "); int id = Integer.parseInt(sc.nextLine().trim());
        System.out.print("Nueva referencia del proveedor: "); String ref = sc.nextLine();
        System.out.print("Nuevo precio de compra: "); BigDecimal precio = new BigDecimal(sc.nextLine().trim());
        System.out.print("Nuevo plazo de entrega en días: "); int plazo = Integer.parseInt(sc.nextLine().trim());
        servicioProveedores.actualizarAcuerdo(id, ref, precio, plazo);
        System.out.println("Acuerdo actualizado.");
    }

    private void eliminarAcuerdo() throws Exception {
        System.out.println("\n--- Eliminar acuerdo ---");
        listarAcuerdos();
        System.out.print("Id del acuerdo a eliminar: "); int id = Integer.parseInt(sc.nextLine().trim());
        servicioProveedores.eliminarAcuerdo(id);
        System.out.println("Acuerdo eliminado.");
    }

    private Integer pedirProveedorId() throws Exception {
        List<gasolinera.dominio.Proveedor> proveedores = servicioProveedores.listarProveedores();
        if (proveedores.isEmpty()) {
            System.out.println("No hay proveedores registrados.");
            return null;
        }
        System.out.println("Proveedores:");
        for (gasolinera.dominio.Proveedor p : proveedores) {
            System.out.println("  " + p.getId() + " - " + p.getCodigo() + " - " + p.getRazonSocial());
        }
        System.out.print("Id del proveedor: ");
        return Integer.parseInt(sc.nextLine().trim());
    }

    /**
     * Submenú de campañas promocionales (HU-41 a HU-45).
     *
     * Antes de usarlo, MySQL debe estar encendido y configurarse las variables
     * GASOLINERA_MYSQL_URL, GASOLINERA_MYSQL_USER y GASOLINERA_MYSQL_PASSWORD.
     * Si una operación falla, se muestra el motivo y se vuelve a este menú.
     */
    private void menuCampanias() {
        int opcion = -1;

        while (opcion != 0) {
            System.out.println("\n===== CAMPAÑAS (MySQL) =====");
            System.out.println("1. Alta de campaña");
            System.out.println("2. Inscribir cliente en campaña");
            System.out.println("3. Listar campañas");
            System.out.println("4. Listar inscripciones");
            System.out.println("5. Campañas sin inscritos");
            System.out.println("6. Clientes sin campañas");
            System.out.println("0. Volver");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            try {
                switch (opcion) {
                    case 1:
                        altaCampania();
                        break;
                    case 2:
                        inscribirEnCampania();
                        break;
                    case 3:
                        listarCampanias();
                        break;
                    case 4:
                        listarInscripciones();
                        break;
                    case 5:
                        listarCampaniasSinInscritos();
                        break;
                    case 6:
                        listarClientesSinCampanias();
                        break;
                    case 0:
                        System.out.println("Volviendo al menú principal...");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                mostrarError(e);
            }
        }
    }

    /**
     * HU-41: alta de campaña.
     * El código es único y la fecha de fin no puede ser anterior a la de inicio.
     * Si MySQL rechaza los datos (por ejemplo, código repetido), se muestra el error.
     */
    private void altaCampania() throws Exception {
        System.out.println("\n--- Alta de campaña ---");
        System.out.print("Código de campaña (ejemplo: CAMP-01): ");
        String codigo = sc.nextLine();
        System.out.print("Nombre: ");
        String nombre = sc.nextLine();
        System.out.print("Descripción: ");
        String descripcion = sc.nextLine();
        System.out.print("Fecha de inicio (AAAA-MM-DD): ");
        LocalDate fechaInicio = LocalDate.parse(sc.nextLine().trim());
        System.out.print("Fecha de fin (AAAA-MM-DD): ");
        LocalDate fechaFin = LocalDate.parse(sc.nextLine().trim());

        Campania campania = servicioCampanias.altaCampania(
                codigo, nombre, descripcion, fechaInicio, fechaFin);
        System.out.println("Campaña creada correctamente: " + campania.getResumen());
    }

    /**
     * HU-42, HU-44 y HU-45: inscribir un cliente en una campaña.
     * La fecha debe estar dentro del periodo de la campaña y no se puede repetir
     * la misma pareja cliente-campaña. Un mismo cliente sí puede estar en varias.
     */
    private void inscribirEnCampania() throws Exception {
        System.out.println("\n--- Inscribir cliente en campaña ---");
        Campania campania = pedirCampania();
        if (campania == null) {
            return;
        }
        System.out.println("Periodo de la campaña: " + campania.getFechaInicio()
                + " a " + campania.getFechaFin());

        Integer clienteId = pedirClienteIdCampania();
        if (clienteId == null) {
            return;
        }

        System.out.print("Fecha de inscripción (AAAA-MM-DD): ");
        LocalDate fechaInscripcion = LocalDate.parse(sc.nextLine().trim());

        servicioCampanias.inscribirCliente(campania.getId(), clienteId, fechaInscripcion);
        System.out.println("Inscripción registrada en la campaña " + campania.getCodigo()
                + " con fecha " + fechaInscripcion + ".");
    }

    /** Muestra las campañas con su número de inscritos leído de MySQL. */
    private void listarCampanias() throws Exception {
        System.out.println("\n--- Campañas ---");
        List<String> filas = servicioCampanias.listarCampanias();
        if (filas.isEmpty()) {
            System.out.println("No hay campañas registradas.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** Muestra todas las inscripciones con campaña, cliente y fecha. */
    private void listarInscripciones() throws Exception {
        System.out.println("\n--- Inscripciones ---");
        List<String> filas = servicioCampanias.listarInscripciones();
        if (filas.isEmpty()) {
            System.out.println("No hay inscripciones registradas.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-43: campañas que todavía no tienen ningún inscrito. */
    private void listarCampaniasSinInscritos() throws Exception {
        System.out.println("\n--- Campañas sin inscritos ---");
        List<String> filas = servicioCampanias.listarCampaniasSinInscritos();
        if (filas.isEmpty()) {
            System.out.println("Todas las campañas tienen inscritos (o no hay campañas).");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-43: clientes registrados que no participan en ninguna campaña. */
    private void listarClientesSinCampanias() throws Exception {
        System.out.println("\n--- Clientes sin campañas ---");
        List<String> filas = servicioCampanias.listarClientesSinCampanias();
        if (filas.isEmpty()) {
            System.out.println("Todos los clientes están en alguna campaña (o no hay clientes).");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** Lista campañas y devuelve la elegida, o null si no hay o el id no existe. */
    private Campania pedirCampania() throws Exception {
        List<Campania> campanias = servicioCampanias.campaniasParaMenu();
        if (campanias.isEmpty()) {
            System.out.println("No hay campañas. Da de alta una primero.");
            return null;
        }
        System.out.println("Campañas:");
        for (Campania campania : campanias) {
            System.out.println("  " + campania.getId() + " - " + campania.getResumen());
        }
        System.out.print("Id de la campaña: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        for (Campania campania : campanias) {
            if (campania.getId() == id) {
                return campania;
            }
        }
        System.out.println("No existe una campaña con ese id.");
        return null;
    }

    /** Lista clientes de MySQL y devuelve el id elegido, o null si no hay. */
    private Integer pedirClienteIdCampania() throws Exception {
        List<gasolinera.dominio.Cliente> clientes = servicioClientes.listarClientes();
        if (clientes.isEmpty()) {
            System.out.println("No hay clientes en MySQL. Da de alta uno primero.");
            return null;
        }
        System.out.println("Clientes:");
        for (gasolinera.dominio.Cliente cliente : clientes) {
            System.out.println("  " + cliente.getId() + " - " + cliente.getCodigo()
                    + " - " + cliente.getNombre());
        }
        System.out.print("Id del cliente: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        for (gasolinera.dominio.Cliente cliente : clientes) {
            if (cliente.getId() == id) {
                return id;
            }
        }
        System.out.println("No existe un cliente con ese id.");
        return null;
    }

    /**
     * Submenú de personal (HU-16 a HU-23).
     *
     * Antes de usarlo, MySQL debe estar encendido y configurarse las variables
     * GASOLINERA_MYSQL_*. Si falla una operación, se muestra el motivo y se
     * vuelve a este menú sin cerrar la aplicación.
     */
    private void menuPersonal() {
        int opcion = -1;

        while (opcion != 0) {
            System.out.println("\n===== PERSONAL (MySQL) =====");
            System.out.println("1. Alta de empleado");
            System.out.println("2. Asignar función con periodo y condiciones");
            System.out.println("3. Finalizar función (sin borrar el historial)");
            System.out.println("4. Ver historial de funciones de un empleado");
            System.out.println("5. Cambiar estación actual");
            System.out.println("6. Asignar supervisor (sin ciclos)");
            System.out.println("7. Consultar supervisión");
            System.out.println("8. Empleados sin función activa");
            System.out.println("0. Volver");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            try {
                switch (opcion) {
                    case 1:
                        altaEmpleadoPersonal();
                        break;
                    case 2:
                        asignarFuncionPersonal();
                        break;
                    case 3:
                        finalizarFuncionPersonal();
                        break;
                    case 4:
                        verHistorialFunciones();
                        break;
                    case 5:
                        cambiarEstacionEmpleado();
                        break;
                    case 6:
                        asignarSupervisorEmpleado();
                        break;
                    case 7:
                        consultarSupervision();
                        break;
                    case 8:
                        listarSinFuncionActiva();
                        break;
                    case 0:
                        System.out.println("Volviendo al menú principal...");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                mostrarError(e);
            }
        }
    }

    /** HU-16 y HU-23: alta de empleado. Puede no tener ninguna función todavía. */
    private void altaEmpleadoPersonal() throws Exception {
        System.out.println("\n--- Alta de empleado ---");
        System.out.println("Teléfono o email: debes informar al menos uno.");
        System.out.print("Código de empleado (ejemplo: EMP-007): ");
        String codigo = sc.nextLine();
        System.out.print("DNI (ejemplo: 77777777G): ");
        String dni = sc.nextLine();
        System.out.print("Nombre: ");
        String nombre = sc.nextLine();
        System.out.print("Teléfono (puede quedar vacío): ");
        String telefono = sc.nextLine();
        System.out.print("Email (puede quedar vacío): ");
        String email = sc.nextLine();
        System.out.print("Fecha de incorporación (AAAA-MM-DD): ");
        LocalDate fechaIncorporacion = LocalDate.parse(sc.nextLine().trim());

        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }

        Empleado empleado = servicioPersonal.altaEmpleado(codigo, dni, nombre, telefono,
                email, fechaIncorporacion, estacion.getId());
        System.out.println("Empleado creado correctamente: " + empleado.getId()
                + " - " + empleado.getCodigo() + " - " + empleado.getNombre());
        System.out.println("Estación actual: " + estacion.getCodigo()
                + ". No tiene funciones asignadas hasta que se añada un periodo.");
    }

    /**
     * HU-17 y HU-19: asigna un periodo de función.
     * Solo se piden las condiciones del tipo elegido; las demás se envían null.
     */
    private void asignarFuncionPersonal() throws Exception {
        System.out.println("\n--- Asignar función ---");
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }
        Funcion funcion = pedirFuncionPersonal();
        if (funcion == null) {
            return;
        }

        LocalDateTime desde = pedirFechaHora("Desde (AAAA-MM-DD HH:MM): ", true);
        LocalDateTime hasta = pedirFechaHora(
                "Hasta (AAAA-MM-DD HH:MM; vacío = sigue vigente): ", false);

        BigDecimal limite = null;
        String numeroAcreditacion = null;
        LocalDate caducidad = null;
        BigDecimal presupuesto = null;
        Integer nivel = null;

        switch (funcion.getTipo()) {
            case CAJERO:
                System.out.print("Límite de devoluciones (ejemplo: 100.00): ");
                limite = new BigDecimal(sc.nextLine().trim());
                break;
            case EXPENDEDOR:
                System.out.print("Número de acreditación: ");
                numeroAcreditacion = sc.nextLine();
                System.out.print("Caducidad de la acreditación (AAAA-MM-DD): ");
                caducidad = LocalDate.parse(sc.nextLine().trim());
                break;
            case RESPONSABLE_TIENDA:
                System.out.print("Presupuesto de compras (ejemplo: 5000.00): ");
                presupuesto = new BigDecimal(sc.nextLine().trim());
                break;
            case JEFE_ESTACION:
                System.out.print("Nivel de autorización (ejemplo: 2): ");
                nivel = Integer.parseInt(sc.nextLine().trim());
                break;
            default:
                throw new IllegalArgumentException("Tipo de función no reconocido.");
        }

        AsignacionFuncion asignacion = servicioPersonal.asignarFuncion(empleadoId, funcion.getId(),
                funcion.getTipo(), limite, numeroAcreditacion, caducidad, presupuesto, nivel,
                desde, hasta);

        System.out.println("Función asignada correctamente.");
        System.out.println("  ID periodo: " + asignacion.getId()
                + " | Función: " + asignacion.getFuncion().getNombre()
                + " | Condición: " + asignacion.getCondicion().getResumen()
                + " | Hasta: " + (asignacion.getHasta() == null ? "vigente" : asignacion.getHasta()));
    }

    /** HU-18: cierra un periodo vigente; el registro no se borra. */
    private void finalizarFuncionPersonal() throws Exception {
        System.out.println("\n--- Finalizar función ---");
        listarAsignacionesPersonal();
        System.out.print("Id del periodo a finalizar: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        LocalDateTime fechaFin = pedirFechaHora("Fecha de fin (AAAA-MM-DD HH:MM): ", true);
        servicioPersonal.finalizarFuncion(id, fechaFin);
        System.out.println("Periodo cerrado. Sigue visible en el historial.");
    }

    /** Muestra todo el historial de periodos. */
    private void listarAsignacionesPersonal() throws Exception {
        List<String> filas = servicioPersonal.listarAsignaciones();
        if (filas.isEmpty()) {
            System.out.println("No hay periodos de función registrados.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-17 y HU-18: historial de un empleado concreto. */
    private void verHistorialFunciones() throws Exception {
        System.out.println("\n--- Historial de funciones ---");
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }
        List<String> filas = servicioPersonal.listarHistorial(empleadoId);
        if (filas.isEmpty()) {
            System.out.println("Ese empleado no tiene periodos de función registrados.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-20: cambia la estación actual sin tocar ventas antiguas. */
    private void cambiarEstacionEmpleado() throws Exception {
        System.out.println("\n--- Cambiar estación actual ---");
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }
        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }
        servicioPersonal.cambiarEstacion(empleadoId, estacion.getId());
        System.out.println("Estación actual cambiada a " + estacion.getCodigo()
                + ". Las ventas anteriores conservan su estación original.");
    }

    /** HU-21: asignar un supervisor o dejar el campo vacío para quitarlo. */
    private void asignarSupervisorEmpleado() throws Exception {
        System.out.println("\n--- Asignar supervisor ---");
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }
        listarEmpleadosPersonal();
        System.out.println("Deja vacío para dejar al empleado sin supervisor.");
        System.out.print("Id del supervisor: ");
        String texto = sc.nextLine().trim();
        Integer supervisorId = texto.isEmpty() ? null : Integer.parseInt(texto);

        servicioPersonal.asignarSupervisor(empleadoId, supervisorId);
        System.out.println(supervisorId == null
                ? "Supervisor eliminado."
                : "Supervisor asignado correctamente.");
    }

    /** HU-22: empleados sin supervisor y supervisores con varios a cargo. */
    private void consultarSupervision() throws Exception {
        System.out.println("\n--- Consultar supervisión ---");
        List<String> filas = servicioPersonal.listarSupervision();
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-23: empleados que ahora mismo no tienen función vigente. */
    private void listarSinFuncionActiva() throws Exception {
        System.out.println("\n--- Empleados sin función activa ---");
        List<String> filas = servicioPersonal.listarSinFuncionActiva();
        if (filas.isEmpty()) {
            System.out.println("Todos los empleados tienen alguna función vigente (o no hay empleados).");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** Lista empleados y devuelve el id elegido, o null si no hay o no existe. */
    private Integer pedirEmpleadoIdPersonal() throws Exception {
        listarEmpleadosPersonal();
        System.out.print("Id del empleado: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        for (Empleado empleado : servicioPersonal.listarEmpleados()) {
            if (empleado.getId() == id) {
                return id;
            }
        }
        System.out.println("No existe un empleado con ese id.");
        return null;
    }

    /** Apoyo para mostrar el listado de empleados. */
    private void listarEmpleadosPersonal() throws Exception {
        List<Empleado> empleados = servicioPersonal.listarEmpleados();
        if (empleados.isEmpty()) {
            System.out.println("No hay empleados registrados. Da de alta uno primero.");
            return;
        }
        System.out.println("Empleados:");
        for (Empleado empleado : empleados) {
            String supervisor = empleado.getSupervisor() == null
                    ? "sin supervisor" : "supervisor " + empleado.getSupervisor().getCodigo();
            System.out.println("  " + empleado.getId() + " - " + empleado.getCodigo()
                    + " - " + empleado.getNombre()
                    + " | estación " + empleado.getEstacion().getCodigo()
                    + " | " + supervisor);
        }
    }

    /** Lista el catálogo de funciones y devuelve la elegida, o null. */
    private Funcion pedirFuncionPersonal() throws Exception {
        List<Funcion> funciones = servicioPersonal.listarFunciones();
        if (funciones.isEmpty()) {
            System.out.println("No hay funciones. Ejecuta primero la opción 3 para preparar la BD.");
            return null;
        }
        System.out.println("Funciones:");
        for (Funcion funcion : funciones) {
            System.out.println("  " + funcion.getId() + " - " + funcion.getCodigo()
                    + " - " + funcion.getNombre() + " (" + funcion.getTipo() + ")");
        }
        System.out.print("Id de la función: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        for (Funcion funcion : funciones) {
            if (funcion.getId() == id) {
                return funcion;
            }
        }
        System.out.println("No existe una función con ese id.");
        return null;
    }

    /** Lee fechas con hora. Si no es obligatoria, una línea vacía devuelve null. */
    private LocalDateTime pedirFechaHora(String mensaje, boolean obligatoria) {
        System.out.print(mensaje);
        String texto = sc.nextLine().trim();
        if (texto.isEmpty()) {
            if (obligatoria) {
                throw new IllegalArgumentException("La fecha es obligatoria.");
            }
            return null;
        }
        return LocalDateTime.parse(texto.replace(" ", "T"));
    }

    /**
     * Submenú de ventas y cobros de tienda (HU-29 y HU-46 a HU-53).
     *
     * Antes de usarlo, MySQL debe estar encendido y configurarse las variables
     * GASOLINERA_MYSQL_*. Si falla una operación se muestra el motivo y se
     * continúa en este menú; las transacciones evitan ventas a medias.
     */
    private void menuVentas() {
        int opcion = -1;

        while (opcion != 0) {
            System.out.println("\n===== VENTAS Y COBROS (MySQL) =====");
            System.out.println("1. Registrar venta (con cliente o anónima)");
            System.out.println("2. Registrar cobro (puede ser parcial)");
            System.out.println("3. Consultar ticket (líneas y cobros)");
            System.out.println("4. Listar ventas y estado de pago");
            System.out.println("5. Ver estado de pago de una venta");
            System.out.println("0. Volver");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            try {
                switch (opcion) {
                    case 1:
                        registrarVentaMenu();
                        break;
                    case 2:
                        registrarCobroMenu();
                        break;
                    case 3:
                        consultarTicketMenu();
                        break;
                    case 4:
                        listarVentasMenu();
                        break;
                    case 5:
                        estadoPagoMenu();
                        break;
                    case 0:
                        System.out.println("Volviendo al menú principal...");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                mostrarError(e);
            }
        }
    }

    /**
     * HU-46, HU-47 y HU-29: registra una venta.
     * El cliente es opcional; si se deja vacío, la venta queda anónima.
     * El precio de cada línea se copia del catálogo en este momento (HU-48).
     */
    private void registrarVentaMenu() throws Exception {
        System.out.println("\n--- Registrar venta ---");
        System.out.print("Referencia de ticket (ejemplo: T-TEST-001): ");
        String referencia = sc.nextLine();

        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }
        // Reutilizamos la ayuda del submenú de personal: solo lista y valida ids.
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }
        Integer clienteId = pedirClienteIdOpcional();
        LocalDateTime fechaHora = pedirFechaHora(
                "Fecha y hora de la venta (AAAA-MM-DD HH:MM): ", true);

        List<Integer> productoIds = new ArrayList<Integer>();
        List<BigDecimal> cantidades = new ArrayList<BigDecimal>();
        while (true) {
            System.out.print("Id del producto (0 para terminar): ");
            int productoId = Integer.parseInt(sc.nextLine().trim());
            if (productoId == 0) {
                break;
            }
            System.out.print("Cantidad: ");
            BigDecimal cantidad = new BigDecimal(sc.nextLine().trim());
            productoIds.add(productoId);
            cantidades.add(cantidad);
        }

        Venta venta = servicioVentas.registrarVenta(referencia, estacion.getId(), empleadoId,
                clienteId, fechaHora, productoIds, cantidades);
        System.out.println("Venta registrada correctamente.");
        System.out.println(venta.getResumen());
    }

    /** HU-49 y HU-50: añade un cobro; si completa el total, la venta pasa a PAGADA. */
    private void registrarCobroMenu() throws Exception {
        System.out.println("\n--- Registrar cobro ---");
        listarVentasMenu();
        System.out.print("Id de la venta: ");
        int ventaId = Integer.parseInt(sc.nextLine().trim());
        System.out.print("Importe del cobro: ");
        BigDecimal importe = new BigDecimal(sc.nextLine().trim());
        MedioPago medio = pedirMedioPago();
        LocalDateTime fechaHora = pedirFechaHora(
                "Fecha y hora del cobro (AAAA-MM-DD HH:MM): ", true);

        servicioVentas.registrarCobro(ventaId, importe, fechaHora, medio);
        System.out.println("Cobro registrado.");
        System.out.println(servicioVentas.estadoPago(ventaId));
    }

    /** HU-51: muestra cabecera, líneas y cobros de un ticket. */
    private void consultarTicketMenu() throws Exception {
        System.out.println("\n--- Consultar ticket ---");
        listarVentasMenu();
        System.out.print("Id de la venta: ");
        int ventaId = Integer.parseInt(sc.nextLine().trim());
        List<String> filas = servicioVentas.consultarTicket(ventaId);
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** Lista tickets con su estado y totales. */
    private void listarVentasMenu() throws Exception {
        List<String> filas = servicioVentas.listarVentas();
        if (filas.isEmpty()) {
            System.out.println("No hay ventas registradas.");
            return;
        }
        System.out.println("Ventas:");
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-50: estado de pago de una venta concreta. */
    private void estadoPagoMenu() throws Exception {
        System.out.println("\n--- Estado de pago ---");
        listarVentasMenu();
        System.out.print("Id de la venta: ");
        int ventaId = Integer.parseInt(sc.nextLine().trim());
        System.out.println(servicioVentas.estadoPago(ventaId));
    }

    /** Cliente existente o null para venta anónima. */
    private Integer pedirClienteIdOpcional() throws Exception {
        List<gasolinera.dominio.Cliente> clientes = servicioClientes.listarClientes();
        if (clientes.isEmpty()) {
            System.out.println("No hay clientes en MySQL: la venta será anónima.");
            return null;
        }
        System.out.println("Clientes:");
        for (gasolinera.dominio.Cliente cliente : clientes) {
            System.out.println("  " + cliente.getId() + " - " + cliente.getCodigo()
                    + " - " + cliente.getNombre());
        }
        System.out.print("Id del cliente (vacío = venta anónima): ");
        String texto = sc.nextLine().trim();
        if (texto.isEmpty()) {
            return null;
        }
        int id = Integer.parseInt(texto);
        for (gasolinera.dominio.Cliente cliente : clientes) {
            if (cliente.getId() == id) {
                return id;
            }
        }
        throw new IllegalArgumentException("No existe un cliente con ese id.");
    }

    /** Medio de pago de la Fase 2, distinto de los pagos antiguos CSV/JSON. */
    private MedioPago pedirMedioPago() {
        System.out.println("Medio de pago:");
        System.out.println("1. EFECTIVO");
        System.out.println("2. TARJETA");
        System.out.println("3. TRANSFERENCIA");
        System.out.print("Elige una opción: ");
        String opcion = sc.nextLine().trim();
        switch (opcion) {
            case "1":
                return MedioPago.EFECTIVO;
            case "2":
                return MedioPago.TARJETA;
            case "3":
                return MedioPago.TRANSFERENCIA;
            default:
                throw new IllegalArgumentException("Medio de pago no válido.");
        }
    }

    /**
     * Submenú de devoluciones de tienda (HU-54 a HU-60).
     *
     * Antes de usarlo, MySQL debe estar encendido y configurarse las variables
     * GASOLINERA_MYSQL_*. Solo se pueden devolver líneas de ventas PAGADAS.
     * Si falla una operación se muestra el motivo y se vuelve a este menú; la
     * transacción con FOR UPDATE evita devoluciones simultáneas excesivas (HU-57).
     */
    private void menuDevoluciones() {
        int opcion = -1;

        while (opcion != 0) {
            System.out.println("\n===== DEVOLUCIONES (MySQL) =====");
            System.out.println("1. Registrar devolución de una línea pagada");
            System.out.println("2. Consultar devoluciones de un ticket");
            System.out.println("3. Consultar devoluciones de una línea");
            System.out.println("4. Listar todas las devoluciones");
            System.out.println("0. Volver");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            try {
                switch (opcion) {
                    case 1:
                        registrarDevolucionMenu();
                        break;
                    case 2:
                        consultarDevolucionesTicketMenu();
                        break;
                    case 3:
                        consultarDevolucionesLineaMenu();
                        break;
                    case 4:
                        listarDevolucionesMenu();
                        break;
                    case 0:
                        System.out.println("Volviendo al menú principal...");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                mostrarError(e);
            }
        }
    }

    /**
     * HU-54, HU-55, HU-56, HU-58 y HU-60: devuelve parte de una línea.
     * La cantidad se valida según la modalidad del producto y el reintegro se
     * calcula con el precio que se cobró en su día.
     */
    private void registrarDevolucionMenu() throws Exception {
        System.out.println("\n--- Registrar devolución ---");
        List<String> lineas = servicioDevoluciones.lineasParaMenu();
        if (lineas.isEmpty()) {
            System.out.println("No hay líneas de venta. Registra primero una venta (opción 17).");
            return;
        }
        System.out.println("Líneas de venta:");
        for (String fila : lineas) {
            System.out.println(fila);
        }
        System.out.print("Id de la línea a devolver: ");
        int lineaId = Integer.parseInt(sc.nextLine().trim());

        // Reutilizamos la ayuda del submenú de personal: solo lista y valida ids.
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }

        System.out.print("Cantidad a devolver: ");
        BigDecimal cantidad = new BigDecimal(sc.nextLine().trim());
        System.out.print("Motivo de la devolución: ");
        String motivo = sc.nextLine();
        LocalDateTime fechaHora = pedirFechaHora(
                "Fecha y hora de la devolución (AAAA-MM-DD HH:MM): ", true);
        System.out.print("¿Se puede volver a vender la mercancía? (s/n): ");
        boolean aptaParaVenta = sc.nextLine().trim().equalsIgnoreCase("s");

        int id = servicioDevoluciones.registrarDevolucion(
                lineaId, empleadoId, cantidad, motivo, fechaHora, aptaParaVenta);
        System.out.println("Devolución registrada correctamente. Id: " + id);
        System.out.println("La línea original no se ha modificado.");
    }

    /** HU-59: todas las devoluciones de un ticket. */
    private void consultarDevolucionesTicketMenu() throws Exception {
        System.out.println("\n--- Devoluciones de un ticket ---");
        listarVentasMenu();
        System.out.print("Id de la venta: ");
        int ventaId = Integer.parseInt(sc.nextLine().trim());
        List<String> filas = servicioDevoluciones.consultarPorTicket(ventaId);
        if (filas.isEmpty()) {
            System.out.println("Ese ticket no tiene devoluciones registradas.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-59: todas las devoluciones de una línea concreta. */
    private void consultarDevolucionesLineaMenu() throws Exception {
        System.out.println("\n--- Devoluciones de una línea ---");
        List<String> lineas = servicioDevoluciones.lineasParaMenu();
        if (lineas.isEmpty()) {
            System.out.println("No hay líneas de venta.");
            return;
        }
        for (String fila : lineas) {
            System.out.println(fila);
        }
        System.out.print("Id de la línea: ");
        int lineaId = Integer.parseInt(sc.nextLine().trim());
        List<String> filas = servicioDevoluciones.consultarPorLinea(lineaId);
        if (filas.isEmpty()) {
            System.out.println("Esa línea no tiene devoluciones registradas.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** Consulta general de devoluciones. */
    private void listarDevolucionesMenu() throws Exception {
        System.out.println("\n--- Todas las devoluciones ---");
        List<String> filas = servicioDevoluciones.listarTodas();
        if (filas.isEmpty()) {
            System.out.println("No hay devoluciones registradas.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /**
     * Submenú de incidencias de trabajo (HU-61 a HU-65).
     *
     * Antes de usarlo, MySQL debe estar encendido y configurarse las variables
     * GASOLINERA_MYSQL_*. Una incidencia puede abrirse sin responsable; al
     * resolverla se conserva quién la atendió. Si falla algo se muestra el
     * motivo y se continúa en este menú.
     */
    private void menuIncidencias() {
        int opcion = -1;

        while (opcion != 0) {
            System.out.println("\n===== INCIDENCIAS (MySQL) =====");
            System.out.println("1. Abrir incidencia");
            System.out.println("2. Asignar o cambiar responsable");
            System.out.println("3. Dejar sin responsable");
            System.out.println("4. Resolver incidencia");
            System.out.println("5. Listar todas");
            System.out.println("6. Consultar por estado");
            System.out.println("7. Incidencias sin responsable");
            System.out.println("8. Consultar por estación");
            System.out.println("9. Consultar por empleado responsable");
            System.out.println("0. Volver");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            try {
                switch (opcion) {
                    case 1:
                        abrirIncidenciaMenu();
                        break;
                    case 2:
                        asignarResponsableIncidenciaMenu();
                        break;
                    case 3:
                        liberarResponsableIncidenciaMenu();
                        break;
                    case 4:
                        resolverIncidenciaMenu();
                        break;
                    case 5:
                        listarIncidenciasMenu();
                        break;
                    case 6:
                        listarIncidenciasPorEstadoMenu();
                        break;
                    case 7:
                        listarIncidenciasSinResponsableMenu();
                        break;
                    case 8:
                        listarIncidenciasPorEstacionMenu();
                        break;
                    case 9:
                        listarIncidenciasPorEmpleadoMenu();
                        break;
                    case 0:
                        System.out.println("Volviendo al menú principal...");
                        break;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                mostrarError(e);
            }
        }
    }

    /** HU-61 y HU-63: abre la incidencia sin responsable. */
    private void abrirIncidenciaMenu() throws Exception {
        System.out.println("\n--- Abrir incidencia ---");
        System.out.print("Referencia (ejemplo: INC-TEST-01): ");
        String referencia = sc.nextLine();
        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }
        System.out.print("Descripción: ");
        String descripcion = sc.nextLine();
        LocalDateTime fecha = pedirFechaHora(
                "Fecha y hora de apertura (AAAA-MM-DD HH:MM): ", true);

        Incidencia incidencia = servicioIncidencias.abrirIncidencia(
                referencia, estacion.getId(), descripcion, fecha);
        System.out.println("Incidencia abierta correctamente: " + incidencia.getResumen());
    }

    /** HU-62 y HU-63: asigna o cambia el responsable de una incidencia. */
    private void asignarResponsableIncidenciaMenu() throws Exception {
        System.out.println("\n--- Asignar responsable ---");
        Integer incidenciaId = pedirIncidenciaId();
        if (incidenciaId == null) {
            return;
        }
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }
        servicioIncidencias.asignarResponsable(incidenciaId, empleadoId);
        System.out.println("Responsable asignado. Estado: EN_CURSO.");
    }

    /** HU-63: vuelve a dejar la incidencia ABIERTA y sin responsable. */
    private void liberarResponsableIncidenciaMenu() throws Exception {
        System.out.println("\n--- Dejar sin responsable ---");
        Integer incidenciaId = pedirIncidenciaId();
        if (incidenciaId == null) {
            return;
        }
        servicioIncidencias.liberarResponsable(incidenciaId);
        System.out.println("Incidencia sin responsable. Estado: ABIERTA.");
    }

    /** HU-64: resuelve conservando el responsable. */
    private void resolverIncidenciaMenu() throws Exception {
        System.out.println("\n--- Resolver incidencia ---");
        Integer incidenciaId = pedirIncidenciaId();
        if (incidenciaId == null) {
            return;
        }
        servicioIncidencias.resolver(incidenciaId);
        System.out.println("Incidencia resuelta; el responsable se ha conservado.");
    }

    /** Lista todas las incidencias. La reutilizan varias opciones del submenú. */
    private void listarIncidenciasMenu() throws Exception {
        List<String> filas = servicioIncidencias.listarTodas();
        if (filas.isEmpty()) {
            System.out.println("No hay incidencias registradas.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** HU-65: ABIERTA, EN_CURSO o RESUELTA. */
    private void listarIncidenciasPorEstadoMenu() throws Exception {
        System.out.println("\n--- Incidencias por estado ---");
        System.out.print("Estado (ABIERTA / EN_CURSO / RESUELTA): ");
        String estado = sc.nextLine();
        listarResultadosIncidencias(servicioIncidencias.listarPorEstado(estado));
    }

    /** HU-65: solo las que no tienen responsable. */
    private void listarIncidenciasSinResponsableMenu() throws Exception {
        System.out.println("\n--- Incidencias sin responsable ---");
        listarResultadosIncidencias(servicioIncidencias.listarSinResponsable());
    }

    /** HU-65: incidencias de una estación. */
    private void listarIncidenciasPorEstacionMenu() throws Exception {
        System.out.println("\n--- Incidencias por estación ---");
        Estacion estacion = pedirIdEstacion();
        if (estacion == null) {
            return;
        }
        listarResultadosIncidencias(servicioIncidencias.listarPorEstacion(estacion.getId()));
    }

    /** HU-65: incidencias a cargo de un empleado. */
    private void listarIncidenciasPorEmpleadoMenu() throws Exception {
        System.out.println("\n--- Incidencias por empleado ---");
        Integer empleadoId = pedirEmpleadoIdPersonal();
        if (empleadoId == null) {
            return;
        }
        listarResultadosIncidencias(servicioIncidencias.listarPorEmpleado(empleadoId));
    }

    /** Muestra una lista de incidencias o un mensaje si está vacía. */
    private void listarResultadosIncidencias(List<String> filas) {
        if (filas.isEmpty()) {
            System.out.println("No hay incidencias con ese criterio.");
            return;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
    }

    /** Lista incidencias y devuelve el id elegido, o null si no hay. */
    private Integer pedirIncidenciaId() throws Exception {
        List<String> filas = servicioIncidencias.listarTodas();
        if (filas.isEmpty()) {
            System.out.println("No hay incidencias. Abre una primero.");
            return null;
        }
        for (String fila : filas) {
            System.out.println(fila);
        }
        System.out.print("Id de la incidencia: ");
        return Integer.parseInt(sc.nextLine().trim());
    }

    /**
     * Submenú antiguo de clientes/pagos (CSV/JSON).
     * Se conserva para no perder la funcionalidad de la Fase 1.
     */
    private void menuClientesPagos() {
        int opcion = -1;
        boolean primeraVez = true;

        while (opcion != 0) {
            System.out.println("\n===== CLIENTES Y PAGOS (FUNCIONALIDAD ANTERIOR) =====");
            System.out.println("1. Dar de alta cliente");
            System.out.println("2. Listar clientes");
            System.out.println("3. Buscar clientes");
            System.out.println("4. Procesar pago");
            System.out.println("5. Consultar pagos");
            if (primeraVez) {
                System.out.println("6. Convertir CSV a JSON");
            }
            System.out.println("0. Volver al menú principal");
            System.out.print("\nElige una opción: ");

            try {
                opcion = Integer.parseInt(sc.nextLine());
            } catch (Exception e) {
                System.out.println("Introduce un número válido.");
                opcion = -1;
                continue;
            }

            switch (opcion) {
                case 1:
                    gasolinera.registrarCliente();
                    break;
                case 2:
                    List<Cliente> clientes = gasolinera.listarClientes();
                    for (Cliente cliente : clientes) {
                        System.out.println(cliente.getId() + ", " + cliente.getNombre() + ", " + cliente.getTelefono() + ", " + cliente.getMatricula());
                    }
                    break;
                case 3:
                    System.out.print("Introduce el texto a buscar: ");
                    String busqueda = sc.nextLine();
                    List<Cliente> clientes2 = gasolinera.buscarClientes(busqueda);
                    for (Cliente cliente : clientes2) {
                        System.out.println(cliente.getId() + ", " + cliente.getNombre() + ", " + cliente.getTelefono() + ", " + cliente.getMatricula());
                    }
                    break;
                case 4:
                    List<Cliente> clientes3 = gasolinera.listarClientes();
                    for (Cliente cliente : clientes3) {
                        System.out.println(cliente.getId() + ", " + cliente.getNombre() + ", " + cliente.getTelefono() + ", " + cliente.getMatricula());
                    }
                    try {
                        System.out.print("Introduce el ID del cliente: ");
                        int idCliente = Integer.parseInt(sc.nextLine());
                        gasolinera.registrarPago(idCliente);
                    } catch (Exception e) {
                        System.out.println("ID no válido.");
                    }
                    break;
                case 5:
                    List<Pago> pagos = gasolinera.listarPagos();
                    for (Pago pago : pagos) {
                        System.out.println(pago.getId() + ", " + pago.getCliente().getNombre() + ", " + pago.getFecha() + ", "
                                + String.format(Locale.US, "%.2f", pago.getImporte()) + "€, "
                                + String.format(Locale.US, "%.2f", pago.getLitros()) + ", " + pago.getCombustible());
                    }
                    break;
                case 6:
                    if (primeraVez) {
                        MigraCSVToJson.convertir();
                    } else {
                        System.out.println("Opción no válida.");
                    }
                    break;
                case 0:
                    System.out.println("Volviendo al menú principal...");
                    break;
                default:
                    System.out.println("Opción no válida.");
            }

            primeraVez = false;
        }
    }

    private TipoCombustible pedirTipoCombustible() {
        System.out.println("Tipo de combustible:");
        System.out.println("1. GASOLINA_95");
        System.out.println("2. GASOLINA_98");
        System.out.println("3. DIESEL");
        System.out.print("Elige una opción: ");

        String opcion = sc.nextLine().trim();
        switch (opcion) {
            case "1":
                return TipoCombustible.GASOLINA_95;
            case "2":
                return TipoCombustible.GASOLINA_98;
            case "3":
                return TipoCombustible.DIESEL;
            default:
                throw new IllegalArgumentException("Tipo de combustible no válido.");
        }
    }

    private EstadoServicio pedirEstadoServicio() {
        System.out.println("Estado del surtidor:");
        System.out.println("1. OPERATIVO");
        System.out.println("2. AVERIADO");
        System.out.println("3. MANTENIMIENTO");
        System.out.print("Elige una opción: ");

        String opcion = sc.nextLine().trim();
        switch (opcion) {
            case "1":
                return EstadoServicio.OPERATIVO;
            case "2":
                return EstadoServicio.AVERIADO;
            case "3":
                return EstadoServicio.MANTENIMIENTO;
            default:
                throw new IllegalArgumentException("Estado de servicio no válido.");
        }
    }

    private void mostrarEstacion(Estacion estacion) {
        System.out.println("Estación ID: " + estacion.getId()
                + " | Código: " + estacion.getCodigo()
                + " | Nombre: " + estacion.getNombre());
        System.out.println("  Dirección: " + estacion.getDireccion());
        System.out.println("  Teléfono: " + estacion.getTelefono());
        System.out.println("  Fecha apertura: " + estacion.getFechaApertura());

        if (estacion.getConfiguracionFacturacion() != null) {
            System.out.println("  Ficha: " + estacion.getConfiguracionFacturacion().getCodigo()
                    + " | Serie: " + estacion.getConfiguracionFacturacion().getSerieTickets()
                    + " | Siguiente número: " + estacion.getConfiguracionFacturacion().getSiguienteNumero());
        } else {
            System.out.println("  Ficha: (sin ficha)");
        }

        if (estacion.getSurtidores().isEmpty()) {
            System.out.println("  Surtidores: (ninguno)");
        } else {
            System.out.println("  Surtidores:");
            for (Surtidor surtidor : estacion.getSurtidores()) {
                System.out.println("    - ID: " + surtidor.getId()
                        + " | Código equipo: " + surtidor.getCodigoEquipo()
                        + " | Nº visible: " + surtidor.getNumeroVisible()
                        + " | Combustible: " + surtidor.getTipoCombustible().getNombre()
                        + " | Estado: " + surtidor.getEstadoServicio());
            }
        }
    }

    /**
     * Muestra errores de forma comprensible.
     * Si es un error SQL, también muestra SQLState y código para depurar.
     */
    private void mostrarError(Exception e) {
        System.out.println("Ha ocurrido un error: " + e.getMessage());

        if (e instanceof java.sql.SQLException) {
            java.sql.SQLException sql = (java.sql.SQLException) e;
            System.out.println("SQLState: " + sql.getSQLState());
            System.out.println("Código MySQL: " + sql.getErrorCode());
            System.out.println("Revisa: MySQL encendido, variables de entorno y que la base exista.");
        }

        if (e instanceof java.time.format.DateTimeParseException) {
            System.out.println("Formato de fecha incorrecto. Usa AAAA-MM-DD (por ejemplo 2024-05-10) "
                    + "o AAAA-MM-DD HH:MM (por ejemplo 2025-02-01 08:00) según la opción.");
        }

        if (e instanceof NumberFormatException) {
            System.out.println("Debes introducir un número válido.");
        }
    }
}
