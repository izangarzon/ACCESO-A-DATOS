package gasolinera.dominio;

import java.math.BigDecimal;

/** Demuestra el alta por pasos de proveedores y la protección del último acuerdo. */
public final class DemostracionProveedores {

    private DemostracionProveedores() {
    }

    public static void main(String[] args) {
        ProductoEnvasado bolsa = new ProductoEnvasado(1, "FR-500", "Frutos secos, bolsa 500 g",
                new BigDecimal("3.50"), EstadoProducto.ACTIVO, "Bolsa 500 g");
        ProductoGranel granel = new ProductoGranel(2, "FR-GRANEL", "Frutos secos a granel",
                new BigDecimal("7.19"), EstadoProducto.ACTIVO, 2);
        ProductoEnvasado botella = new ProductoEnvasado(3, "AG-1500", "Agua mineral, botella 1,5 L",
                new BigDecimal("0.85"), EstadoProducto.ACTIVO, "Botella 1,5 L");

        // Alta en varios pasos: primero los productos y proveedores, después los acuerdos.
        Proveedor norte = new Proveedor(1, "PROV-N", "B12345678", "Distribuidora Norte, S.L.",
                "912345678", null);
        Proveedor sur = new Proveedor(2, "PROV-S", "B87654321", "Suministros Sur, S.L.",
                null, "pedidos@sur.example");
        Proveedor este = new Proveedor(3, "PROV-E", "B11223344", "Almacenes Este, S.L.",
                "933445566", null);

        System.out.println("=== Alta en varios pasos: antes de crear acuerdos ===");
        imprimirProveedor(norte);
        imprimirProveedor(sur);
        imprimirProveedor(este);
        imprimirProducto(bolsa);
        imprimirProducto(granel);
        imprimirProducto(botella);
        if (norte.estaCompleto() || sur.estaCompleto() || este.estaCompleto()
                || bolsa.estaCompleto() || granel.estaCompleto() || botella.estaCompleto()) {
            throw new AssertionError("Sin acuerdos ningún elemento debería estar completo.");
        }

        AcuerdoSuministro acuerdoNorteBolsa = new AcuerdoSuministro(1, norte, bolsa,
                "A-500", new BigDecimal("2.90"), 2);
        AcuerdoSuministro acuerdoNorteGranel = new AcuerdoSuministro(2, norte, granel,
                "A-GR", new BigDecimal("5.80"), 3);
        AcuerdoSuministro acuerdoSurBolsa = new AcuerdoSuministro(3, sur, bolsa,
                "S-500", new BigDecimal("2.75"), 1);
        AcuerdoSuministro acuerdoSurBotella = new AcuerdoSuministro(4, sur, botella,
                "S-AG", new BigDecimal("0.60"), 2);
        AcuerdoSuministro acuerdoEsteBolsa = new AcuerdoSuministro(5, este, bolsa,
                "E-500", new BigDecimal("2.80"), 4);

        System.out.println("\n=== Después de crear los acuerdos ===");
        imprimirProveedor(norte);
        imprimirProveedor(sur);
        imprimirProveedor(este);
        imprimirProducto(bolsa);
        imprimirProducto(granel);
        imprimirProducto(botella);

        System.out.println("\n=== Acuerdos del producto con varios proveedores ===");
        imprimirAcuerdos(bolsa);
        imprimirAcuerdos(granel);
        imprimirAcuerdos(botella);

        System.out.println("\n=== Reglas comprobadas en el modelo Java ===");
        comprobarFallo(() -> new Proveedor(6, "PROV-SIN", "B55555555", "Sin contacto", null, null),
                "al menos un medio de contacto");
        comprobarFallo(() -> new AcuerdoSuministro(7, norte, bolsa, "DUPLICADO",
                new BigDecimal("2.90"), 2), "Ya existe un acuerdo");
        comprobarFallo(() -> new AcuerdoSuministro(8, este, granel, "PRECIO-CERO",
                BigDecimal.ZERO, 1), "mayor que cero");
        comprobarFallo(() -> acuerdoNorteGranel.eliminar(), "último acuerdo");
        comprobarFallo(() -> acuerdoSurBotella.eliminar(), "último acuerdo");
        comprobarFallo(() -> acuerdoEsteBolsa.eliminar(), "último acuerdo");

        System.out.println("\n=== Baja permitida: el proveedor y el producto siguen con acuerdos ===");
        acuerdoNorteBolsa.eliminar();
        imprimirProveedor(norte);
        imprimirProducto(bolsa);

        if (!norte.estaCompleto() || !sur.estaCompleto() || !este.estaCompleto()
                || !bolsa.estaCompleto() || !granel.estaCompleto() || !botella.estaCompleto()
                || norte.getAcuerdos().size() != 1 || bolsa.getAcuerdos().size() != 2) {
            throw new AssertionError("El estado final de proveedores y productos no es el esperado.");
        }
        System.out.println("\nDemostración completada correctamente.");
    }

    private static void imprimirProveedor(Proveedor proveedor) {
        System.out.println("  " + proveedor.getCodigo() + " - " + proveedor.getRazonSocial()
                + " | teléfono: " + proveedor.getTelefono()
                + " | email: " + proveedor.getEmail()
                + " | acuerdos: " + proveedor.getAcuerdos().size()
                + " | completo: " + proveedor.estaCompleto());
    }

    private static void imprimirProducto(Producto producto) {
        System.out.println("  " + producto.getReferencia() + " - " + producto.getDescripcion()
                + " | acuerdos: " + producto.getAcuerdos().size()
                + " | completo: " + producto.estaCompleto());
    }

    private static void imprimirAcuerdos(Producto producto) {
        System.out.println("  " + producto.getReferencia() + ":");
        for (AcuerdoSuministro acuerdo : producto.getAcuerdos()) {
            System.out.println("    " + acuerdo.getResumen());
        }
    }

    private static void comprobarFallo(Runnable operacion, String textoEsperado) {
        try {
            operacion.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            if (!e.getMessage().contains(textoEsperado)) {
                throw new AssertionError("Mensaje de error inesperado: " + e.getMessage());
            }
            System.out.println("  Rechazado: " + e.getMessage());
            return;
        }
        throw new AssertionError("Se esperaba un error que contuviera: " + textoEsperado);
    }
}
