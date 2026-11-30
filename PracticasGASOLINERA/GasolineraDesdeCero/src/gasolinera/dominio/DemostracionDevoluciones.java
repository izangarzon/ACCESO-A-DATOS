package gasolinera.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Demuestra devoluciones parciales, sucesivas y con el precio de la venta original. */
public final class DemostracionDevoluciones {

    private DemostracionDevoluciones() {
    }

    public static void main(String[] args) {
        Estacion estacion = new Estacion(1, "EST-1", "Estación Centro", "Calle Mayor 1",
                "910000000", LocalDate.of(2020, 1, 1));
        Empleado empleado = new Empleado(1, "EMP-1", "12345678Z", "Ana", "600111111", null,
                LocalDate.of(2022, 1, 1), estacion);
        ProductoGranel granel = new ProductoGranel(1, "FR-GRANEL", "Frutos secos a granel",
                new BigDecimal("7.19"), EstadoProducto.ACTIVO, 2);
        ProductoEnvasado bolsa = new ProductoEnvasado(2, "FR-500", "Bolsa 500 g",
                new BigDecimal("3.50"), EstadoProducto.ACTIVO, "Bolsa 500 g");

        LocalDateTime ahora = LocalDateTime.of(2026, 6, 15, 11, 0);
        Venta venta = new Venta(1, "TICK-010", estacion, empleado, null, ahora);
        LineaVenta lineaGranel = venta.agregarLinea(1, granel, 1,
                new BigDecimal("1.25"), granel.getPrecioVenta());
        LineaVenta lineaBolsa = venta.agregarLinea(2, bolsa, 2,
                new BigDecimal("2"), bolsa.getPrecioVenta());
        venta.registrar();
        venta.registrarCobro(1, venta.getImporteTotal(), ahora, MedioPago.TARJETA);
        venta.confirmarPago();

        Venta sinPagar = new Venta(2, "TICK-011", estacion, empleado, null, ahora);
        LineaVenta lineaSinPagar = sinPagar.agregarLinea(2, bolsa, 1,
                new BigDecimal("1"), bolsa.getPrecioVenta());
        sinPagar.registrar();

        // El catálogo cambia, pero las devoluciones usan el precio cobrado en la venta.
        granel.setPrecioVenta(new BigDecimal("12.00"));
        bolsa.setPrecioVenta(new BigDecimal("9.00"));

        System.out.println("=== Venta pagada y precios cambiados después ===");
        System.out.println("  " + venta.getResumen());
        imprimirLinea(lineaGranel);
        imprimirLinea(lineaBolsa);

        System.out.println("\n=== Devoluciones registradas ===");
        Devolucion d1 = new Devolucion(1, lineaGranel, empleado, new BigDecimal("0.50"),
                "Exceso de peso", ahora.plusDays(1), false);
        Devolucion d2 = new Devolucion(2, lineaGranel, empleado, new BigDecimal("0.30"),
                "Producto dañado", ahora.plusDays(2), false);
        Devolucion d3 = new Devolucion(3, lineaGranel, empleado, new BigDecimal("0.45"),
                "Último resto de la pesada", ahora.plusDays(3), false);
        Devolucion d4 = new Devolucion(4, lineaBolsa, empleado, new BigDecimal("1"),
                "Envase roto", ahora.plusDays(1), true);
        imprimirDevolucion(d1);
        imprimirDevolucion(d2);
        imprimirDevolucion(d3);
        imprimirDevolucion(d4);

        System.out.println("\n=== Reglas comprobadas en el modelo Java ===");
        comprobarFallo(() -> new Devolucion(5, lineaGranel, empleado, new BigDecimal("0.10"),
                "Otra más", ahora, false), "más de lo comprado");
        comprobarFallo(() -> new Devolucion(6, lineaBolsa, empleado, new BigDecimal("0.50"),
                "Media bolsa", ahora, false), "entero");
        comprobarFallo(() -> new Devolucion(7, lineaSinPagar, empleado, new BigDecimal("1"),
                "Venta sin pagar", ahora, false), "venta pagada");

        if (lineaGranel.cantidadDevuelta().compareTo(new BigDecimal("1.25")) != 0
                || lineaGranel.importeReintegrado().compareTo(new BigDecimal("8.99")) != 0
                || lineaGranel.getCantidad().compareTo(new BigDecimal("1.25")) != 0
                || lineaGranel.getPrecioUnitario().compareTo(new BigDecimal("7.19")) != 0
                || d1.getImporteReintegrado().compareTo(new BigDecimal("3.60")) != 0
                || d3.getImporteReintegrado().compareTo(new BigDecimal("3.23")) != 0
                || d4.getImporteReintegrado().compareTo(new BigDecimal("3.50")) != 0
                || !d4.isAptaParaVenta() || d1.isAptaParaVenta()) {
            throw new AssertionError("El resultado de las devoluciones no es el esperado.");
        }
        System.out.println("El granel reintegra 3.60 + 2.16 + 3.23 = 8.99: ");
        System.out.println("la última devolución se topa con el importe pendiente de la línea.");
        System.out.println("La línea original sigue con 1.25 kg a 7.19 € y no se ha modificado.");
        System.out.println("\nDemostración completada correctamente.");
    }

    private static void imprimirLinea(LineaVenta linea) {
        System.out.println("    " + linea.getResumen());
    }

    private static void imprimirDevolucion(Devolucion devolucion) {
        System.out.println("  " + devolucion.getResumen()
                + " | empleado: " + devolucion.getEmpleado().getNombre());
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
