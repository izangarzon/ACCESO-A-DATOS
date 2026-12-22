package gasolinera.persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Abre conexiones JDBC contra MySQL.
 *
 * ANTES DE EJECUTAR: define en tu equipo estas variables de entorno:
 *   GASOLINERA_MYSQL_URL  = jdbc:mysql://localhost:3306/gasolinera_mysql?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
 *   GASOLINERA_MYSQL_USER = usuario MySQL
 *   GASOLINERA_MYSQL_PASSWORD = contraseña MySQL
 *
 * En PowerShell se puede hacer con:
 *   $env:GASOLINERA_MYSQL_URL = "jdbc:mysql://localhost:3306/gasolinera_mysql?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
 *   $env:GASOLINERA_MYSQL_USER = "gasolinera"
 *   $env:GASOLINERA_MYSQL_PASSWORD = "1234"
 *
 * En IntelliJ: Run > Edit Configurations > Environment variables.
 *
 * No se guardan credenciales por defecto en el código: si falta alguna variable,
 * la conexión falla con un mensaje claro.
 * Quien llama a getConnection() es responsable de cerrar la conexión, por
 * ejemplo con try-with-resources.
 */
public final class ConexionMySQL {

    private static final String VARIABLE_URL = "GASOLINERA_MYSQL_URL";
    private static final String VARIABLE_USUARIO = "GASOLINERA_MYSQL_USER";
    private static final String VARIABLE_CLAVE = "GASOLINERA_MYSQL_PASSWORD";

    private ConexionMySQL() {
        // Clase de utilidad: no tiene sentido crear objetos de este tipo.
    }

    /**
     * Abre una conexión nueva con MySQL usando la configuración del entorno.
     * Si falta el driver o alguna variable, lanza SQLException con mensaje claro.
     */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                    "No se encuentra el driver MySQL en el classpath. "
                            + "Añade mysql-connector-j o ejecuta con Maven (mvn exec:java ...).", e);
        }

        String url = leerVariableObligatoria(VARIABLE_URL);
        String usuario = leerVariableObligatoria(VARIABLE_USUARIO);
        String clave = leerVariableObligatoria(VARIABLE_CLAVE);
        return DriverManager.getConnection(url, usuario, clave);
    }

    /**
     * Devuelve un resumen seguro para mostrar por pantalla.
     * No muestra la contraseña.
     */
    public static String getResumenConfiguracion() {
        String url = System.getenv(VARIABLE_URL);
        String usuario = System.getenv(VARIABLE_USUARIO);
        String clave = System.getenv(VARIABLE_CLAVE);

        String urlMostrada = (url == null || url.isBlank()) ? "(no configurada)" : url;
        String usuarioMostrado = (usuario == null || usuario.isBlank()) ? "(no configurado)" : usuario;
        String claveMostrada = (clave == null || clave.isBlank()) ? "no configurada" : "configurada";

        return "URL=" + urlMostrada
                + ", usuario=" + usuarioMostrado
                + ", contraseña " + claveMostrada + " (no se muestra por seguridad)";
    }

    private static String leerVariableObligatoria(String nombre) throws SQLException {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            throw new SQLException("Falta la variable de entorno " + nombre
                    + ". Configúrala antes de ejecutar (PowerShell/IntelliJ). "
                    + "No se guardan credenciales en el código.");
        }
        return valor;
    }
}
