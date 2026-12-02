package gasolinera.persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Abre conexiones JDBC contra MySQL.
 *
 * ANTES DE EJECUTAR: define en tu equipo estas variables de entorno:
 *   GASOLINERA_MYSQL_URL  = jdbc:mysql://localhost:3306/gasolinera_mysql
 *   GASOLINERA_MYSQL_USER = gasolinera
 *   GASOLINERA_MYSQL_PASSWORD = tu contraseña
 *
 * En PowerShell se puede hacer con:
 *   $env:GASOLINERA_MYSQL_URL = "jdbc:mysql://localhost:3306/gasolinera_mysql"
 *   $env:GASOLINERA_MYSQL_USER = "gasolinera"
 *   $env:GASOLINERA_MYSQL_PASSWORD = "1234"
 *
 * En IntelliJ: Run > Edit Configurations > Environment variables.
 *
 * Los valores por debajo son solo de ejemplo, tomados de la Práctica 2. No
 * escribas credenciales reales en este archivo: usa siempre las variables.
 * Quien llama a getConnection() es responsable de cerrar la conexión, por
 * ejemplo con try-with-resources.
 */
public final class ConexionMySQL {

    private static final String VARIABLE_URL = "GASOLINERA_MYSQL_URL";
    private static final String VARIABLE_USUARIO = "GASOLINERA_MYSQL_USER";
    private static final String VARIABLE_CLAVE = "GASOLINERA_MYSQL_PASSWORD";

    private static final String URL_POR_DEFECTO =
            "jdbc:mysql://localhost:3306/gasolinera_mysql?useSSL=false"
                    + "&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USUARIO_POR_DEFECTO = "gasolinera";
    private static final String CLAVE_POR_DEFECTO = "1234";

    private ConexionMySQL() {
    }

    /** Devuelve una conexión nueva. No comprueba si la base tiene tablas. */
    public static Connection getConnection() throws SQLException {
        String url = valorConfigurado(VARIABLE_URL, URL_POR_DEFECTO);
        String usuario = valorConfigurado(VARIABLE_USUARIO, USUARIO_POR_DEFECTO);
        String clave = valorConfigurado(VARIABLE_CLAVE, CLAVE_POR_DEFECTO);
        // Con JDBC 4 el driver se registra solo; no hace falta Class.forName.
        return DriverManager.getConnection(url, usuario, clave);
    }

    /** Resumen para mensajes y demostraciones. Nunca muestra la contraseña. */
    public static String getResumenConfiguracion() {
        String clave = System.getenv(VARIABLE_CLAVE);
        return "URL: " + valorConfigurado(VARIABLE_URL, URL_POR_DEFECTO)
                + " | usuario: " + valorConfigurado(VARIABLE_USUARIO, USUARIO_POR_DEFECTO)
                + " | contraseña: " + (clave == null || clave.isBlank()
                    ? "valor de ejemplo del aula" : "definida en " + VARIABLE_CLAVE);
    }

    private static String valorConfigurado(String variable, String valorPorDefecto) {
        String valor = System.getenv(variable);
        return valor == null || valor.isBlank() ? valorPorDefecto : valor;
    }
}
