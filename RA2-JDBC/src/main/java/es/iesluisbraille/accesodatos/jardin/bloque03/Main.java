/*
 * Justificación de la conexión por argumentos
 * -------------------------------------------
 * Los datos de conexión (URL, usuario y contraseña) no se escriben dentro del
 * código porque pueden cambiar según el ordenador, el usuario de la base o el
 * entorno donde se ejecute el programa. Si estuvieran fijos habría que modificar
 * y recompilar Main.java cada vez, además de dejar una contraseña visible en el
 * código fuente. Recibiéndolos por argumentos, el mismo programa sirve para
 * cualquier base del jardín botánico sin tocar el código.
 *
 * Gestor elegido:
 *   - El gestor principal es MySQL/MariaDB, usando la base ra2_botanico que se
 *     puede tener arrancada con XAMPP.
 *   - Como alternativa local, el programa también admite SQLite sobre el fichero
 *     botanico.sqlite del proyecto, para poder trabajar sin arrancar el servidor.
 *
 * El modo se elige por el número de argumentos:
 *   - 1 argumento  -> SQLite.      Orden: url JDBC.
 *   - 3 argumentos -> MySQL/MariaDB. Orden: url, usuario, contraseña.
 *   - Cualquier otro número de argumentos muestra el uso y termina.
 *
 * Ejemplos de argumentos (en IntelliJ, campo "Program arguments"):
 *   MySQL/MariaDB:
 *     "jdbc:mysql://localhost:3306/ra2_botanico" botanico 1234
 *   SQLite:
 *     "jdbc:sqlite:botanico.sqlite"
 *
 * Ejemplo completo desde terminal en Windows (hay que incluir en el classpath
 * las clases compiladas y el jar del driver correspondiente):
 *   java -cp "build\classes\java\main;ruta\mysql-connector-j-26.7.0.jar" ^
 *     es.iesluisbraille.accesodatos.jardin.bloque03.Main ^
 *     "jdbc:mysql://localhost:3306/ra2_botanico" botanico 1234
 *
 *   java -cp "build\classes\java\main;ruta\sqlite-jdbc-3.53.4.0.jar" ^
 *     es.iesluisbraille.accesodatos.jardin.bloque03.Main ^
 *     "jdbc:sqlite:botanico.sqlite"
 *
 * La base debe existir ya con las tablas y los datos de clase. Este programa
 * solo ejecuta consultas SELECT: no crea ni modifica tablas ni datos.
 */

package es.iesluisbraille.accesodatos.jardin.bloque03;

import es.iesluisbraille.accesodatos.Arbol;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

/**
 * Ejecuta las cinco consultas de la práctica P2 sobre la base del jardín
 * botánico. La conexión se recibe por argumentos para no fijar credenciales
 * dentro del código.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // Se admiten dos modos: SQLite (1 argumento) o MySQL/MariaDB (3 argumentos).
        if (args.length != 1 && args.length != 3) {
            mostrarUso();
            return;
        }

        // Una sola conexión se reutiliza en las cinco consultas y se cierra al final.
        try (Connection conexion = abrirConexion(args)) {
            consultaArbolesAdultos(conexion);
            consultaArbolesConParcela(conexion);
            consultaEspeciesAbundantes(conexion);
            consultaArbolesSobreMedia(conexion);
            consultaArbolPorId(conexion);
        } catch (SQLException e) {
            // Error de conexión o de alguna consulta. Se informa y se termina sin
            // lanzar la excepción por pantalla.
            System.err.println("Error de base de datos: " + e.getMessage());
            System.err.println("Comprueba la URL, el usuario, la contraseña y que la base exista.");
        }
    }

    /**
     * Abre la conexión según el número de argumentos recibidos.
     * SQLite necesita solo la URL; MySQL/MariaDB necesita URL, usuario y contraseña.
     */
    private static Connection abrirConexion(String[] args) throws SQLException {
        if (args.length == 1) {
            return DriverManager.getConnection(args[0]);
        }
        return DriverManager.getConnection(args[0], args[1], args[2]);
    }

    /** Muestra por terminal las dos formas de ejecutar el programa. */
    private static void mostrarUso() {
        System.err.println("Uso incorrecto. Debes pasar 1 argumento (SQLite) o 3 (MySQL/MariaDB).");
        System.err.println();
        System.err.println("MySQL/MariaDB:");
        System.err.println("  Main \"jdbc:mysql://localhost:3306/ra2_botanico\" botanico 1234");
        System.err.println("  Orden: url, usuario, contraseña");
        System.err.println();
        System.err.println("SQLite:");
        System.err.println("  Main \"jdbc:sqlite:botanico.sqlite\"");
        System.err.println("  Orden: url JDBC del fichero");
    }

    /**
     * Consulta 1: árboles con 20 años o más.
     * El filtro, el orden y el límite se resuelven en SQL.
     */
    private static void consultaArbolesAdultos(Connection conexion) throws SQLException {
        String sql = """
                SELECT id, nombre, especie, edad
                FROM arbol
                WHERE edad >= 20
                ORDER BY edad DESC, id ASC
                LIMIT 10
                """;

        System.out.println();
        System.out.println("== 1. Árboles adultos (20 años o más) ==");

        try (Statement sentencia = conexion.createStatement();
             ResultSet filas = sentencia.executeQuery(sql)) {

            if (!filas.next()) {
                System.out.println("No hay árboles con 20 años o más.");
                return;
            }

            System.out.printf(Locale.ROOT, "%-6s %-24s %-24s %6s%n",
                    "ID", "Nombre", "Especie", "Edad");
            System.out.printf(Locale.ROOT, "%-6s %-24s %-24s %6s%n",
                    "------", "------------------------", "------------------------", "------");

            do {
                System.out.printf(Locale.ROOT, "%-6d %-24s %-24s %6d%n",
                        filas.getInt("id"),
                        filas.getString("nombre"),
                        filas.getString("especie"),
                        filas.getInt("edad"));
            } while (filas.next());
        }
    }

    /**
     * Consulta 2: JOIN entre arbol y parcela.
     * Los dos nombres se distinguen con alias SQL: nombre_arbol y nombre_parcela.
     */
    private static void consultaArbolesConParcela(Connection conexion) throws SQLException {
        String sql = """
                SELECT a.id AS arbol_id,
                       a.nombre AS nombre_arbol,
                       p.nombre AS nombre_parcela
                FROM arbol a
                JOIN parcela p ON p.id = a.parcela_id
                ORDER BY a.id
                LIMIT 10
                """;

        System.out.println();
        System.out.println("== 2. Árboles y su parcela ==");

        try (Statement sentencia = conexion.createStatement();
             ResultSet filas = sentencia.executeQuery(sql)) {

            if (!filas.next()) {
                System.out.println("No hay árboles con parcela asignada.");
                return;
            }

            System.out.printf(Locale.ROOT, "%-8s %-24s %-24s%n",
                    "ID árbol", "Nombre del árbol", "Nombre de la parcela");
            System.out.printf(Locale.ROOT, "%-8s %-24s %-24s%n",
                    "--------", "------------------------", "------------------------");

            do {
                System.out.printf(Locale.ROOT, "%-8d %-24s %-24s%n",
                        filas.getInt("arbol_id"),
                        filas.getString("nombre_arbol"),
                        filas.getString("nombre_parcela"));
            } while (filas.next());
        }
    }

    /**
     * Consulta 3: especies con 100 árboles o más.
     * La agrupación y el filtro de grupos se resuelven con GROUP BY y HAVING.
     * No se limita el número de grupos.
     */
    private static void consultaEspeciesAbundantes(Connection conexion) throws SQLException {
        String sql = """
                SELECT especie, COUNT(*) AS total
                FROM arbol
                GROUP BY especie
                HAVING COUNT(*) >= 100
                ORDER BY total DESC, especie ASC
                """;

        System.out.println();
        System.out.println("== 3. Especies con 100 árboles o más ==");

        try (Statement sentencia = conexion.createStatement();
             ResultSet filas = sentencia.executeQuery(sql)) {

            if (!filas.next()) {
                System.out.println("No hay especies con 100 árboles o más.");
                return;
            }

            System.out.printf(Locale.ROOT, "%-28s %8s%n", "Especie", "Total");
            System.out.printf(Locale.ROOT, "%-28s %8s%n", "----------------------------", "--------");

            do {
                System.out.printf(Locale.ROOT, "%-28s %8d%n",
                        filas.getString("especie"),
                        filas.getInt("total"));
            } while (filas.next());
        }
    }

    /**
     * Consulta 4: árboles por encima de la altura media.
     * La media se calcula con una subconsulta SQL, no en Java.
     */
    private static void consultaArbolesSobreMedia(Connection conexion) throws SQLException {
        String sql = """
                SELECT id, nombre, altura
                FROM arbol
                WHERE altura > (SELECT AVG(altura) FROM arbol)
                ORDER BY altura DESC, id ASC
                LIMIT 10
                """;

        System.out.println();
        System.out.println("== 4. Árboles por encima de la altura media ==");

        try (Statement sentencia = conexion.createStatement();
             ResultSet filas = sentencia.executeQuery(sql)) {

            if (!filas.next()) {
                System.out.println("No hay árboles por encima de la altura media.");
                return;
            }

            System.out.printf(Locale.ROOT, "%-6s %-24s %8s%n",
                    "ID", "Nombre", "Altura");
            System.out.printf(Locale.ROOT, "%-6s %-24s %8s%n",
                    "------", "------------------------", "--------");

            do {
                System.out.printf(Locale.ROOT, "%-6d %-24s %8.2f%n",
                        filas.getInt("id"),
                        filas.getString("nombre"),
                        filas.getDouble("altura"));
            } while (filas.next());
        }
    }

    /**
     * Consulta 5: recupera el árbol con id = 4 como objeto Arbol.
     */
    private static void consultaArbolPorId(Connection conexion) throws SQLException {
        System.out.println();
        System.out.println("== 5. Árbol con id = 4 ==");

        Arbol arbol = buscarArbol(conexion);

        if (arbol == null) {
            System.out.println("No se ha encontrado el árbol con id = 4.");
        } else {
            System.out.println(arbol);
        }
    }

    /**
     * Consulta el árbol de id = 4 y lo devuelve como objeto Arbol.
     * Cierra su Statement y su ResultSet, pero NO cierra la conexión recibida.
     * Devuelve null si no existe la fila.
     */
    static Arbol buscarArbol(Connection conexion) throws SQLException {
        String sql = "SELECT id, nombre, especie, edad, altura FROM arbol WHERE id = 4";

        try (Statement sentencia = conexion.createStatement();
             ResultSet filas = sentencia.executeQuery(sql)) {

            if (!filas.next()) {
                return null;
            }

            return new Arbol(
                    filas.getInt("id"),
                    filas.getString("nombre"),
                    filas.getString("especie"),
                    filas.getInt("edad"),
                    filas.getDouble("altura"));
        }
    }
}
