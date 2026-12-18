import java.util.Scanner;

/**
 * Punto de entrada de la aplicación.
 *
 * ANTES DE EJECUTAR:
 * - La aplicación usa JSON/CSV en la parte antigua.
 * - Para las opciones MySQL, configura:
 *     GASOLINERA_MYSQL_URL
 *     GASOLINERA_MYSQL_USER
 *     GASOLINERA_MYSQL_PASSWORD
 *
 * COMO FALLA:
 * - Si MySQL no está disponible, el menú muestra el motivo y vuelve al menú.
 * - La funcionalidad antigua de clientes/pagos sigue funcionando por separado.
 */
public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        // Mantener las implementaciones antiguas: no se borra CSV ni JSON.
        I_AlmacenamientoCliente almacenamientoCliente = new AlmacenamientoClienteJson("clientes.json");
        I_AlmacenamientoPago almacenamientoPago = new AlmacenamientoPagoJson("pagos.json", almacenamientoCliente);
        Gasolinera gasolinera = new Gasolinera(almacenamientoCliente, almacenamientoPago, sc);

        // El menú nuevo coordina Fase 1 (clientes/pagos) y Fase 2 (MySQL).
        Menu menu = new Menu(sc, gasolinera);
        menu.mostrar();
    }
}
