package gasolinera.persistencia;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Utilidad para preparar/restablecer la base de datos de pruebas de la Fase 2 (HU-07/RA2.e).
 * Ejecuta las sentencias DDL/DML necesarias y deja la BD en su estado inicial.
 * La BD de pruebas se configura por variables de entorno (sin credenciales reales en Git).
 *
 * Ejecuta en orden:
 *   1. sql/01_esquema.sql   -> borra/crea la BD de pruebas y crea tablas
 *   2. sql/02_triggers.sql  -> crea trigger de historial de precios
 *   3. sql/03_datos.sql     -> carga datos de ejemplo
 *
 * ANTES DE EJECUTAR:
 * - Configura las variables de entorno (obligatorias, sin valores por defecto):
 *     GASOLINERA_MYSQL_URL      (ejemplo: jdbc:mysql://localhost:3306/gasolinera_mysql?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC)
 *     GASOLINERA_MYSQL_USER     (ejemplo: gasolinera)
 *     GASOLINERA_MYSQL_PASSWORD (ejemplo: 1234)
 * - Ten MySQL encendido.
 * - Ejecuta desde la carpeta del proyecto, para que encuentre la carpeta sql/.
 *
 * SI FALLA:
 * - "Unknown database": la URL apunta a una base que no existe; esta utilidad
 *   intentará conectar al servidor quitando el nombre de la base.
 * - "Access denied": usuario o contraseña incorrectos.
 * - "No se encuentra el fichero": ejecuta desde la carpeta PracticasGASOLINERA/GasolineraDesdeCero.
 */
public class PrepararBD {

    public static void main(String[] args) {
        System.out.println("=== Preparación/restablecimiento de la base de datos de pruebas ===");
        System.out.println("Configuración: " + ConexionMySQL.getResumenConfiguracion());
        System.out.println();

        // Rutas de los scripts en orden. Se buscan en la carpeta de trabajo actual.
        List<Path> scripts = new ArrayList<Path>();
        scripts.add(Path.of("sql", "01_esquema.sql"));
        scripts.add(Path.of("sql", "02_triggers.sql"));
        scripts.add(Path.of("sql", "03_datos.sql"));

        try {
            for (Path script : scripts) {
                ejecutarScript(script);
            }
            System.out.println();
            System.out.println("Base de datos preparada/restablecida correctamente.");
            System.out.println("Puedes ejecutar ahora la aplicación con el menú.");
        } catch (Exception e) {
            // Mostramos un mensaje claro para que se pueda corregir.
            System.out.println();
            System.out.println("ERROR al preparar la base de datos: " + e.getMessage());
            System.out.println("Revisa la conexión, las variables de entorno y que MySQL esté encendido.");
            if (e instanceof SQLException) {
                SQLException sqlException = (SQLException) e;
                System.out.println("SQLState: " + sqlException.getSQLState());
                System.out.println("Código MySQL: " + sqlException.getErrorCode());
            }
        }
    }

    /**
     * Lee un script SQL y ejecuta sus sentencias una a una.
     * Soporta el comando DELIMITER usado en 02_triggers.sql.
     */
    public static void ejecutarScript(Path rutaScript) throws IOException, SQLException {
        if (!Files.exists(rutaScript)) {
            throw new IOException("No se encuentra el fichero: " + rutaScript.toAbsolutePath());
        }

        System.out.println("Ejecutando: " + rutaScript);
        String contenido = Files.readString(rutaScript, StandardCharsets.UTF_8);
        List<String> sentencias = separarSentencias(contenido);

        try (Connection conexion = abrirConexionParaScripts();
             Statement statement = conexion.createStatement()) {

            for (String sentencia : sentencias) {
                // Ejecutamos cada sentencia. Algunas no devuelven resultados (CREATE, DROP, INSERT...).
                statement.execute(sentencia);
            }
        }

        System.out.println("  OK (" + sentencias.size() + " sentencias)");
    }

    /**
     * Abre una conexión para ejecutar scripts.
     * Si la URL apunta a una base que todavía no existe (01_esquema.sql la crea),
     * intentamos conectar al servidor sin indicar base de datos.
     */
    private static Connection abrirConexionParaScripts() throws SQLException {
        String url = leerVariableObligatoria("GASOLINERA_MYSQL_URL");
        String usuario = leerVariableObligatoria("GASOLINERA_MYSQL_USER");
        String clave = leerVariableObligatoria("GASOLINERA_MYSQL_PASSWORD");

        try {
            return DriverManager.getConnection(url, usuario, clave);
        } catch (SQLException e) {
            // Si la base no existe, quitamos el nombre de la base de la URL.
            String urlServidor = urlSinBaseDatos(url);
            if (!urlServidor.equals(url)) {
                System.out.println("  La base indicada no existe todavía. Conectando al servidor para crearla...");
                return DriverManager.getConnection(urlServidor, usuario, clave);
            }
            throw e;
        }
    }

    /**
     * Quita el nombre de la base de datos de la URL JDBC.
     * Ejemplo: jdbc:mysql://localhost:3306/gasolinera_mysql?x=1 -> jdbc:mysql://localhost:3306/?x=1
     */
    private static String urlSinBaseDatos(String url) {
        int inicioParametros = url.indexOf('?');
        String base = inicioParametros >= 0 ? url.substring(0, inicioParametros) : url;
        String parametros = inicioParametros >= 0 ? url.substring(inicioParametros) : "";

        int ultimaBarra = base.lastIndexOf('/');
        if (ultimaBarra < 0) {
            return url;
        }

        // Comprobamos que la barra pertenece a la parte del host/puerto (jdbc:mysql://host:3306/...)
        String antes = base.substring(0, ultimaBarra + 1);
        if (!antes.contains("://")) {
            return url;
        }

        return antes + parametros;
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

    /**
     * Separa un script SQL en sentencias ejecutables.
     * Es un parser sencillo pensado para los scripts de esta práctica.
     */
    private static List<String> separarSentencias(String contenido) {
        List<String> sentencias = new ArrayList<String>();
        String delimitador = ";";
        StringBuilder actual = new StringBuilder();

        String[] lineas = contenido.split("\\R");
        for (String linea : lineas) {
            String lineaLimpia = linea.trim();

            // Saltamos líneas vacías y comentarios.
            if (lineaLimpia.isEmpty() || lineaLimpia.startsWith("--")) {
                continue;
            }

            // Cambio de delimitador (lo usa 02_triggers.sql para el trigger).
            if (lineaLimpia.toUpperCase().startsWith("DELIMITER ")) {
                delimitador = lineaLimpia.substring("DELIMITER ".length()).trim();
                continue;
            }

            actual.append(linea);
            actual.append("\n");

            String textoActual = actual.toString().trim();
            if (textoActual.endsWith(delimitador)) {
                String sentencia = textoActual.substring(0, textoActual.length() - delimitador.length()).trim();
                if (!sentencia.isEmpty()) {
                    sentencias.add(sentencia);
                }
                actual.setLength(0);
            }
        }

        // Si queda algo sin delimitador final, lo añadimos.
        String resto = actual.toString().trim();
        if (!resto.isEmpty()) {
            sentencias.add(resto);
        }

        return sentencias;
    }
}