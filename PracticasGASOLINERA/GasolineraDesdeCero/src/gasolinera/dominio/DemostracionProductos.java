package gasolinera.dominio;

import java.math.BigDecimal;

/** Demuestra las dos modalidades de producto y una línea de ticket común para ambas. */
public final class DemostracionProductos {

    private DemostracionProductos() {
    }

    public static void main(String[] args) {
        ProductoEnvasado bolsa = new ProductoEnvasado(1, "FR-500", "Frutos secos, bolsa 500 g",
                new BigDecimal("3.50"), EstadoProducto.ACTIVO, "Bolsa 500 g");
        ProductoEnvasado bolsaGrande = new ProductoEnvasado(2, "FR-1000", "Frutos secos, bolsa 1 kg",
                new BigDecimal("6.75"), EstadoProducto.ACTIVO, "Bolsa 1 kg");
        ProductoGranel granel = new ProductoGranel(3, "FR-GRANEL", "Frutos secos a granel",
                new BigDecimal("7.19"), EstadoProducto.ACTIVO, 2);
        ProductoEnvasado retirado = new ProductoEnvasado(4, "FR-ANTIGUO", "Envase antiguo",
                new BigDecimal("2.00"), EstadoProducto.RETIRADO, "Bolsa 250 g");

        System.out.println("=== Catálogo ===");
        imprimirProducto(bolsa, "formato: " + bolsa.getFormatoEnvase());
        imprimirProducto(bolsaGrande, "formato: " + bolsaGrande.getFormatoEnvase());
        imprimirProducto(granel, "decimales de pesada: " + granel.getPrecisionPesada());
        imprimirProducto(retirado, "formato: " + retirado.getFormatoEnvase());

        LineaTicket lineaBolsa = new LineaTicket(bolsa, new BigDecimal("3"));
        LineaTicket lineaGranel = new LineaTicket(granel, new BigDecimal("1.25"));
        LineaTicket lineaAntigua = new LineaTicket(retirado, new BigDecimal("2"));

        System.out.println("\n=== Líneas de ticket preparadas por el mismo proceso ===");
        System.out.println("  " + lineaBolsa.getResumen());
        System.out.println("  " + lineaGranel.getResumen());
        System.out.println("  " + lineaAntigua.getResumen());

        System.out.println("\n=== Reglas comprobadas en el modelo Java ===");
        comprobarFallo(() -> new LineaTicket(bolsa, new BigDecimal("1.5")), "entero");
        comprobarFallo(() -> new LineaTicket(granel, new BigDecimal("1.234")), "precisión de pesada");
        comprobarFallo(() -> new ProductoEnvasado(5, "PRECIO-CERO", "Precio cero",
                BigDecimal.ZERO, EstadoProducto.ACTIVO, "Bolsa 1 kg"), "mayor que cero");
        comprobarFallo(() -> new ProductoGranel(6, "PESADA-CERO", "Sin precisión",
                new BigDecimal("1.00"), EstadoProducto.ACTIVO, 0), "positivo");

        if (lineaBolsa.getImporte().compareTo(new BigDecimal("10.50")) != 0
                || lineaGranel.getImporte().compareTo(new BigDecimal("8.99")) != 0
                || lineaAntigua.getImporte().compareTo(new BigDecimal("4.00")) != 0) {
            throw new AssertionError("Los importes calculados no son los esperados.");
        }
        System.out.println("Importes correctos; 1.25 x 7.19 = 8.9875 se redondea a 8.99.");
        System.out.println("\nDemostración completada correctamente.");
    }

    private static void imprimirProducto(Producto producto, String detalle) {
        System.out.println(producto.getReferencia() + " - " + producto.getDescripcion()
                + " | " + producto.getModalidad().getNombre()
                + " | precio: " + producto.getPrecioVenta()
                + " | estado: " + producto.getEstado()
                + " | " + detalle);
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
