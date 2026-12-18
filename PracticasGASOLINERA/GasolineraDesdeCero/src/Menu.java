import gasolinera.dominio.ConfiguracionFacturacion;
import gasolinera.dominio.Estacion;
import gasolinera.dominio.EstadoServicio;
import gasolinera.dominio.Surtidor;
import gasolinera.dominio.TipoCombustible;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.PrepararBD;
import gasolinera.servicios.ServicioEstaciones;

import java.nio.file.Path;
import java.time.LocalDate;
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
    private final Gasolinera gasolinera;

    public Menu(Scanner sc, Gasolinera gasolinera) {
        this.sc = sc;
        this.gasolinera = gasolinera;
        this.servicioEstaciones = new ServicioEstaciones();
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
            System.out.println("9. Clientes y pagos (CSV/JSON, funcionalidad anterior)");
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
        System.out.println("Si no están definidas, se usan valores de ejemplo (solo para entorno de clase).");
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
            System.out.println("Formato de fecha incorrecto. Usa AAAA-MM-DD, por ejemplo 2024-05-10.");
        }

        if (e instanceof NumberFormatException) {
            System.out.println("Debes introducir un número válido.");
        }
    }
}
