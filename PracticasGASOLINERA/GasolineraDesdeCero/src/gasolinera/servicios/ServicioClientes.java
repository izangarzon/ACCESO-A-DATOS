package gasolinera.servicios;

import gasolinera.dominio.Cliente;
import gasolinera.dominio.TarjetaFidelizacion;
import gasolinera.persistencia.ClienteDAO;
import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.TarjetaFidelizacionDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Servicio de clientes y tarjetas de fidelización de la Fase 2 (HU-24 a HU-28).
 *
 * No reemplaza al almacenamiento CSV/JSON de la Fase 1: convive con él.
 * La venta anónima (HU-29) queda para cuando se implementen las ventas (HU-46),
 * porque necesita la tabla venta.
 */
public class ServicioClientes {

    private final ClienteDAO clienteDAO;
    private final TarjetaFidelizacionDAO tarjetaDAO;

    public ServicioClientes() {
        this.clienteDAO = new ClienteDAO();
        this.tarjetaDAO = new TarjetaFidelizacionDAO();
    }

    /**
     * Alta de cliente (HU-24 y HU-25).
     * El constructor de Cliente ya exige al menos teléfono o email, igual que MySQL.
     */
    public Cliente altaCliente(String codigo, String nombre, String telefono,
                               String email, String matricula) throws SQLException {
        // No creamos un Cliente con id 0: el modelo exige ids positivos porque
        // los objetos vienen de MySQL. Validamos antes los datos obligatorios.
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código del cliente es obligatorio.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del cliente es obligatorio.");
        }

        String telefonoFinal = textoOpcional(telefono);
        String emailFinal = textoOpcional(email);
        if (telefonoFinal == null && emailFinal == null) {
            throw new IllegalArgumentException("Debe informarse al menos un medio de contacto.");
        }
        String matriculaFinal = textoOpcional(matricula);

        try (Connection conexion = ConexionMySQL.getConnection()) {
            if (clienteDAO.existeCodigo(conexion, codigo.trim())) {
                throw new IllegalArgumentException("Ya existe un cliente con ese código.");
            }

            int id = clienteDAO.insertar(conexion, codigo.trim(), nombre.trim(),
                    telefonoFinal, emailFinal, matriculaFinal);

            // Ahora sí construimos el objeto con el id real asignado por MySQL.
            return new Cliente(id, codigo.trim(), nombre.trim(),
                    telefonoFinal, emailFinal, matriculaFinal);
        }
    }

    /** Convierte un texto vacío en null, igual que hace Validaciones.textoOpcional. */
    private String textoOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }

    /**
     * Lista clientes con su tarjeta asignada, si la tienen (HU-27 y HU-28).
     * Los clientes sin tarjeta aparecen con getTarjeta() == null.
     */
    public List<Cliente> listarClientes() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            List<Cliente> clientes = clienteDAO.listarTodos(conexion);
            tarjetaDAO.cargarAsignadasEnClientes(conexion, clientes);
            return clientes;
        }
    }

    /** Alta de una tarjeta sin titular (HU-26). */
    public TarjetaFidelizacion altaTarjetaLibre(String numero, LocalDate fechaEmision) throws SQLException {
        // Igual que en Cliente: validamos antes porque el modelo exige id positivo.
        if (numero == null || numero.isBlank()) {
            throw new IllegalArgumentException("El número de tarjeta es obligatorio.");
        }
        if (fechaEmision == null) {
            throw new IllegalArgumentException("La fecha de emisión es obligatoria.");
        }

        String numeroFinal = numero.trim();
        try (Connection conexion = ConexionMySQL.getConnection()) {
            if (tarjetaDAO.existeNumero(conexion, numeroFinal)) {
                throw new IllegalArgumentException("Ya existe una tarjeta con ese número.");
            }

            int id = tarjetaDAO.insertar(conexion, numeroFinal, fechaEmision);
            return new TarjetaFidelizacion(id, numeroFinal, fechaEmision);
        }
    }

    /** Lista tarjetas que siguen en el lote, sin titular (HU-28). */
    public List<TarjetaFidelizacion> listarTarjetasLibres() throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            return tarjetaDAO.listarLibres(conexion);
        }
    }

    /**
     * Asigna una tarjeta libre a un cliente (HU-27).
     *
     * El objeto Cliente se valida en Java (una sola tarjeta y fecha coherente)
     * y la UPDATE de MySQL vuelve a exigir que la tarjeta siga libre. Así se
     * evita que dos terminales asignen la misma tarjeta a la vez.
     */
    public Cliente asignarTarjeta(String numeroTarjeta, int clienteId,
                                  LocalDate fechaAsignacion) throws SQLException {
        try (Connection conexion = ConexionMySQL.getConnection()) {
            Cliente cliente = clienteDAO.buscarPorId(conexion, clienteId);
            if (cliente == null) {
                throw new IllegalArgumentException("No existe un cliente con ese id.");
            }

            TarjetaFidelizacion tarjeta = tarjetaDAO.buscarLibrePorNumero(conexion, numeroTarjeta);
            if (tarjeta == null) {
                throw new IllegalArgumentException(
                        "No hay ninguna tarjeta libre con ese número (o ya está asignada).");
            }

            // Validación de dominio: el cliente no puede tener otra tarjeta y
            // la fecha no puede ser anterior a la emisión.
            cliente.asignarTarjeta(tarjeta, fechaAsignacion);

            int filas = tarjetaDAO.asignar(conexion, tarjeta.getId(), clienteId, fechaAsignacion);
            if (filas == 0) {
                throw new IllegalStateException("La tarjeta fue asignada por otra operación. Repite la consulta.");
            }

            return cliente;
        }
    }
}
