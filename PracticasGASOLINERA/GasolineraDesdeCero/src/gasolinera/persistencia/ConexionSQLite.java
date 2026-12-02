package gasolinera.persistencia;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Abre conexiones JDBC contra SQLite.
 *
 * El fichero se llama gasolinera.sqlite y se busca en el directorio desde el
 * que se ejecuta el programa. Si no existe, se crea vacío: eso permite probar
 * la conexión antes de tener un esquema SQLite preparado.
 *
 * SQLite desactiva las claves foráneas en cada conexión nueva, así que hay que
 * ejecutar PRAGMA foreign_keys = ON nada más abrir. Si no se hiciera, las FK
 * del esquema no se cumplirían aunque estén declaradas.
 *
 * Quien llama a getConnection() es responsable de cerrar la conexión, por
 * ejemplo con try-with-resources.
 */
public final class ConexionSQLite {

    private static final String NOMBRE_ARCHIVO = "gasolinera.sqlite";

    private ConexionSQLite() {
    }

    /** Ruta absoluta del fichero, para poder mostrarla en los mensajes. */
    public static Path getRutaArchivo() {
        return Path.of(NOMBRE_ARCHIVO).toAbsolutePath().normalize();
    }

    /** Devuelve una conexión nueva con las claves foráneas activadas. */
    public static Connection getConnection() throws SQLException {
        Path archivo = getRutaArchivo();
        crearFicheroSiFalta(archivo);

        String url = "jdbc:sqlite:" + archivo;
        Connection conexion = DriverManager.getConnection(url);
        try (Statement configuracion = conexion.createStatement()) {
            configuracion.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException error) {
            conexion.close();
            throw error;
        }
        return conexion;
    }

    private static void crearFicheroSiFalta(Path archivo) throws SQLException {
        try {
            if (!Files.exists(archivo)) {
                Path carpeta = archivo.getParent();
                if (carpeta != null) {
                    Files.createDirectories(carpeta);
                }
                Files.createFile(archivo);
            }
        } catch (IOException error) {
            throw new SQLException("No se pudo crear el fichero SQLite " + archivo
                    + ". Comprueba los permisos de la carpeta: " + error.getMessage(), error);
        }
    }
}
