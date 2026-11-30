package gasolinera.dominio;

import java.time.LocalDate;
import java.util.List;

/** Demuestra clientes, contacto, lote de tarjetas, asignación y liberación. */
public final class DemostracionClientes {

    private DemostracionClientes() {
    }

    public static void main(String[] args) {
        Cliente ana = new Cliente(1, "CLI-001", "Ana", "600111111", null, "1234ABC");
        Cliente luis = new Cliente(2, "CLI-002", "Luis", null, "luis@correo.com", null);
        Cliente marta = new Cliente(3, "CLI-003", "Marta", "600333333", "marta@correo.com", null);

        LocalDate emision = LocalDate.of(2026, 1, 10);
        LocalDate entrega = LocalDate.of(2026, 2, 1);
        TarjetaFidelizacion t1 = new TarjetaFidelizacion(1, "TAR-001", emision);
        TarjetaFidelizacion t2 = new TarjetaFidelizacion(2, "TAR-002", emision);
        TarjetaFidelizacion t3 = new TarjetaFidelizacion(3, "TAR-003", emision);
        List<TarjetaFidelizacion> lote = List.of(t1, t2, t3);

        System.out.println("=== Clientes ===");
        imprimirCliente(ana);
        imprimirCliente(luis);
        imprimirCliente(marta);

        System.out.println("\n=== Lote recibido, todavía sin entregar ===");
        for (TarjetaFidelizacion tarjeta : lote) {
            System.out.println("  " + tarjeta.getResumen());
        }

        ana.asignarTarjeta(t1, entrega);
        luis.asignarTarjeta(t2, entrega);

        System.out.println("\n=== Tras entregar dos tarjetas ===");
        for (TarjetaFidelizacion tarjeta : lote) {
            System.out.println("  " + tarjeta.getResumen());
        }

        System.out.println("\n=== Reglas comprobadas en el modelo Java ===");
        comprobarFallo(() -> ana.asignarTarjeta(t3, entrega), "ya tiene una tarjeta");
        comprobarFallo(() -> marta.asignarTarjeta(t1, entrega), "ya tiene titular");
        comprobarFallo(() -> marta.asignarTarjeta(t3, LocalDate.of(2026, 1, 1)),
                "anterior a la de emisión");
        comprobarFallo(() -> new Cliente(4, "CLI-004", "Sin contacto", null, null, null),
                "al menos un medio de contacto");

        // Una tarjeta liberada puede entregarse después a otro cliente.
        ana.liberarTarjeta();
        marta.asignarTarjeta(t1, LocalDate.of(2026, 3, 1));

        System.out.println("\n=== Estado final ===");
        imprimirCliente(ana);
        imprimirCliente(marta);
        System.out.println("  Tarjeta reasignada: " + t1.getResumen());

        if (ana.getTarjeta() != null || t1.getTitular() != marta || t3.isAsignada()) {
            throw new AssertionError("El estado final de las tarjetas no es el esperado.");
        }
        System.out.println("\nDemostración completada correctamente.");
    }

    private static void imprimirCliente(Cliente cliente) {
        String contacto = cliente.getTelefono() == null
                ? cliente.getEmail() : cliente.getTelefono();
        String tarjeta = cliente.getTarjeta() == null
                ? "ninguna" : cliente.getTarjeta().getNumero();
        System.out.println(cliente.getCodigo() + " - " + cliente.getNombre()
                + " | contacto: " + contacto
                + " | matrícula: " + cliente.getMatricula()
                + " | tarjeta: " + tarjeta);
    }

    private static void comprobarFallo(Runnable operacion, String textoEsperado) {
        try {
            operacion.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            if (!e.getMessage().contains(textoEsperado)) {
                throw new AssertionError("Mensaje de error inesperado: " + e.getMessage());
            }
            return;
        }
        throw new AssertionError("Se esperaba un error que contuviera: " + textoEsperado);
    }
}
