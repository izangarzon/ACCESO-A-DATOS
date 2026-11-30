package gasolinera.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Demuestra ventas, líneas con precio copiado, cobros parciales y anónimas. */
public final class DemostracionVentas {

    private DemostracionVentas() {
    }

    public static void main(String[] args) {
        Estacion estacion = new Estacion(1, "EST-1", "Estación Centro", "Calle Mayor 1",
                "910000000", LocalDate.of(2020, 1, 1));
        Empleado empleado = new Empleado(1, "EMP-1", "12345678Z", "Ana", "600111111", null,
                LocalDate.of(2022, 1, 1), estacion);
        Cliente cliente = new Cliente(1, "CLI-1", "Luis", null, "luis@correo.com", null);

        ProductoEnvasado bolsa = new ProductoEnvasado(1, "FR-500", "Frutos secos, bolsa 500 g",
                new BigDecimal("3.50"), EstadoProducto.ACTIVO, "Bolsa 500 g");
        ProductoGranel granel = new ProductoGranel(2, "FR-GRANEL", "Frutos secos a granel",
                new BigDecimal("7.19"), EstadoProducto.ACTIVO, 2);

        LocalDateTime ahora = LocalDateTime.of(2026, 6, 15, 10, 30);
        Venta venta = new Venta(1, "TICK-001", estacion, empleado, cliente, ahora);
        Venta vacia = new Venta(2, "TICK-002", estacion, empleado, null, ahora);
        Venta anonima = new Venta(3, "TICK-003", estacion, empleado, null, ahora);

        System.out.println("=== Antes de registrar ===");
        imprimirVenta(venta);
        imprimirVenta(vacia);
        comprobarFallo(() -> vacia.registrar(), "al menos una línea");

        LineaVenta lineaBolsa = venta.agregarLinea(1, bolsa, 1,
                new BigDecimal("2"), bolsa.getPrecioVenta());
        LineaVenta lineaGranel = venta.agregarLinea(2, granel, 2,
                new BigDecimal("1.25"), granel.getPrecioVenta());
        comprobarFallo(() -> venta.agregarLinea(3, bolsa, 2,
                new BigDecimal("1"), bolsa.getPrecioVenta()), "número de orden");
        venta.registrar();

        System.out.println("\n=== Venta registrada ===");
        imprimirVenta(venta);
        imprimirLinea(lineaBolsa);
        imprimirLinea(lineaGranel);

        bolsa.setPrecioVenta(new BigDecimal("9.99"));
        granel.setPrecioVenta(new BigDecimal("20.00"));
        if (venta.getImporteTotal().compareTo(new BigDecimal("15.99")) != 0
                || lineaBolsa.getImporte().compareTo(new BigDecimal("7.00")) != 0
                || lineaGranel.getImporte().compareTo(new BigDecimal("8.99")) != 0) {
            throw new AssertionError("Un cambio de precio del catálogo alteró un ticket antiguo.");
        }
        System.out.println("Los precios del catálogo cambiaron, pero el ticket sigue con 15.99 €.");

        System.out.println("\n=== Cobros parciales ===");
        comprobarFallo(() -> venta.confirmarPago(), "debe coincidir");
        Cobro efectivo = venta.registrarCobro(1, new BigDecimal("10.00"),
                ahora.plusMinutes(1), MedioPago.EFECTIVO);
        imprimirCobro(efectivo);
        comprobarFallo(() -> venta.confirmarPago(), "debe coincidir");
        Cobro tarjeta = venta.registrarCobro(2, new BigDecimal("5.99"),
                ahora.plusMinutes(2), MedioPago.TARJETA);
        imprimirCobro(tarjeta);
        venta.confirmarPago();
        imprimirVenta(venta);
        comprobarFallo(() -> venta.registrarCobro(3, BigDecimal.ONE,
                ahora, MedioPago.TARJETA), "ya está pagada");

        System.out.println("\n=== Venta anónima ===");
        anonima.agregarLinea(4, bolsa, 1, new BigDecimal("1"), bolsa.getPrecioVenta());
        anonima.registrar();
        anonima.registrarCobro(5, anonima.getImporteTotal(), ahora, MedioPago.TRANSFERENCIA);
        anonima.confirmarPago();
        imprimirVenta(anonima);

        if (venta.getEstado() != EstadoVenta.PAGADA || venta.getCobros().size() != 2
                || anonima.getCliente() != null || anonima.getEstado() != EstadoVenta.PAGADA
                || vacia.getEstado() != EstadoVenta.BORRADOR) {
            throw new AssertionError("El estado final de las ventas no es el esperado.");
        }
        System.out.println("\nDemostración completada correctamente.");
    }

    private static void imprimirVenta(Venta venta) {
        System.out.println("  " + venta.getResumen());
    }

    private static void imprimirLinea(LineaVenta linea) {
        System.out.println("    " + linea.getResumen());
    }

    private static void imprimirCobro(Cobro cobro) {
        System.out.println("    " + cobro.getResumen());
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
