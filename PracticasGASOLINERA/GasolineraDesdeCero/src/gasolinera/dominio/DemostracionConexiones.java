package gasolinera.dominio;

import gasolinera.persistencia.ConexionMySQL;
import gasolinera.persistencia.ConexionSQLite;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Comprueba que las dos conexiones JDBC se abren y se cierran correctamente.
 * No ejecuta inserciones ni consultas de datos: solo muestra metadatos.
 */
public final class DemostracionConexiones {

    private DemostracionConexiones() {
    }

    public static void main(String[] args) {
        boolean mysqlCorrecta = probarMySQL();
        boolean sqliteCorrecta = probarSQLite();

        System.out.println("\n=== Resumen ===");
        System.out.println("SQLite: " + (sqliteCorrecta
                ? "conexión correcta" : "FALLÓ; revisa el aviso anterior"));
        System.out.println("MySQL: " + (mysqlCorrecta
                ? "conexión correcta" : "no disponible en este equipo; revisa el aviso anterior"));

        if (!sqliteCorrecta) {
            throw new AssertionError("La conexión SQLite debe funcionar en esta demostración.");
        }
        System.out.println("\nDemostración completada correctamente.");
    }

    private static boolean probarMySQL() {
        System.out.println("=== MySQL ===");
        System.out.println("  Configuración: " + ConexionMySQL.getResumenConfiguracion());
        try (Connection conexion = ConexionMySQL.getConnection()) {
            mostrarDatos(conexion);
            System.out.println("  La conexión se ha cerrado al salir de try-with-resources.");
            return true;
        } catch (SQLException error) {
            mostrarError("MySQL", "ConexionMySQL.getConnection()",
                    "src/gasolinera/persistencia/ConexionMySQL.java", error,
                    "Define GASOLINERA_MYSQL_URL, GASOLINERA_MYSQL_USER y "
                            + "GASOLINERA_MYSQL_PASSWORD; comprueba que MySQL esté iniciado "
                            + "y que exista la base gasolinera_mysql (sql/01_esquema.sql).");
            return false;
        }
    }

    private static boolean probarSQLite() {
        System.out.println("\n=== SQLite ===");
        Path archivo = ConexionSQLite.getRutaArchivo();
        System.out.println("  Fichero: " + archivo);
        try (Connection conexion = ConexionSQLite.getConnection()) {
            mostrarDatos(conexion);
            try (Statement consulta = conexion.createStatement();
                 ResultSet resultado = consulta.executeQuery("PRAGMA foreign_keys")) {
                if (resultado.next()) {
                    System.out.println("  Claves foráneas (PRAGMA): " + resultado.getInt(1));
                }
            }
            System.out.println("  La conexión se ha cerrado al salir de try-with-resources.");
            return true;
        } catch (SQLException error) {
            mostrarError("SQLite", "ConexionSQLite.getConnection()",
                    "src/gasolinera/persistencia/ConexionSQLite.java", error,
                    "Comprueba que la carpeta permita crear " + archivo
                            + " y que el driver sqlite-jdbc esté en el classpath (pom.xml).");
            return false;
        }
    }

    private static void mostrarDatos(Connection conexion) throws SQLException {
        DatabaseMetaData datos = conexion.getMetaData();
        System.out.println("  Gestor: " + datos.getDatabaseProductName());
        System.out.println("  Versión del gestor: " + datos.getDatabaseProductVersion());
        System.out.println("  Driver: " + datos.getDriverName());
        System.out.println("  URL: " + datos.getURL());
        System.out.println("  Conexión válida: " + conexion.isValid(2));
        System.out.println("  Auto-commit: " + conexion.getAutoCommit());
    }

    /**
     * El error se explica con motivo, lugar y solución para que se pueda corregir
     * sin tener que depurar. La primera línea propia señala clase, método y línea.
     */
    private static void mostrarError(String gestor, String metodo, String archivo,
                                     SQLException error, String correccion) {
        System.err.println("No se pudo conectar con " + gestor + ".");
        System.err.println("  Motivo: " + error.getMessage());
        System.err.println("  SQLState: " + error.getSQLState()
                + " | código: " + error.getErrorCode());
        System.err.println("  Dónde: " + metodo + " (" + archivo + ")");
        System.err.println("  Pila: " + primeraLineaPropia(error));
        System.err.println("  Cómo corregirlo: " + correccion);
    }

    private static String primeraLineaPropia(SQLException error) {
        for (StackTraceElement elemento : error.getStackTrace()) {
            if (elemento.getClassName().startsWith("gasolinera.")) {
                return elemento.toString();
            }
        }
        StackTraceElement[] traza = error.getStackTrace();
        return traza.length == 0 ? "sin información de línea" : traza[0].toString();
    }
}
