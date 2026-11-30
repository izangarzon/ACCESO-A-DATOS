package gasolinera.dominio;

import java.time.LocalDate;

/** Demuestra campañas vacías, inscripciones y las reglas de fechas y duplicados. */
public final class DemostracionCampanias {

    private DemostracionCampanias() {
    }

    public static void main(String[] args) {
        Cliente ana = new Cliente(1, "CLI-001", "Ana", "600111111", null, null);
        Cliente luis = new Cliente(2, "CLI-002", "Luis", null, "luis@correo.com", null);
        Cliente marta = new Cliente(3, "CLI-003", "Marta", "600333333", null, null);

        Campania verano = new Campania(1, "CAMP-VERANO", "Verano 2026", "Descuentos de verano",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 31));
        Campania navidad = new Campania(2, "CAMP-NAVIDAD", "Navidad 2026", "Promoción de Navidad",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        Campania sinInscritos = new Campania(3, "CAMP-SIN", "Sin inscritos", "Aún no empieza",
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        System.out.println("=== Campañas recién registradas (sin inscritos) ===");
        imprimirCampania(verano);
        imprimirCampania(navidad);
        imprimirCampania(sinInscritos);
        imprimirCliente(ana);
        imprimirCliente(marta);

        verano.inscribir(1, ana, LocalDate.of(2026, 6, 15));
        verano.inscribir(2, luis, LocalDate.of(2026, 7, 2));
        navidad.inscribir(3, ana, LocalDate.of(2026, 12, 5));
        navidad.inscribir(4, marta, LocalDate.of(2026, 12, 20));

        System.out.println("\n=== Después de inscribir ===");
        imprimirCampania(verano);
        imprimirCampania(navidad);
        imprimirCampania(sinInscritos);
        imprimirCliente(ana);
        imprimirCliente(marta);
        System.out.println("  Marta no tiene tarjeta y sí está inscrita: "
                + (marta.getTarjeta() == null && marta.estaInscritoEn(navidad)));

        System.out.println("\n=== Inscripciones guardadas con su fecha ===");
        imprimirInscripciones(verano);
        imprimirInscripciones(navidad);

        System.out.println("\n=== Reglas comprobadas en el modelo Java ===");
        comprobarFallo(() -> verano.inscribir(5, ana, LocalDate.of(2026, 7, 1)), "ya está inscrito");
        comprobarFallo(() -> verano.inscribir(6, marta, LocalDate.of(2026, 5, 31)), "dentro del periodo");
        comprobarFallo(() -> navidad.inscribir(7, luis, LocalDate.of(2027, 1, 1)), "dentro del periodo");
        comprobarFallo(() -> new Campania(4, "CAMP-MAL", "Fechas mal", "Fin anterior al inicio",
                LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 1)), "anterior a la de inicio");
        comprobarFallo(() -> verano.setFechas(
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 8, 1)), "anterior a la de inicio");

        if (verano.getInscripciones().size() != 2 || navidad.getInscripciones().size() != 2
                || !sinInscritos.getInscripciones().isEmpty()
                || ana.getInscripciones().size() != 2 || marta.getInscripciones().size() != 1
                || !verano.getFechaInicio().equals(LocalDate.of(2026, 6, 1))) {
            throw new AssertionError("El estado final de campañas e inscripciones no es el esperado.");
        }
        System.out.println("\nDemostración completada correctamente.");
    }

    private static void imprimirCampania(Campania campania) {
        System.out.println("  " + campania.getResumen());
    }

    private static void imprimirCliente(Cliente cliente) {
        System.out.println("  " + cliente.getCodigo() + " - " + cliente.getNombre()
                + " | tarjeta: " + (cliente.getTarjeta() == null
                    ? "ninguna" : cliente.getTarjeta().getNumero())
                + " | inscripciones: " + cliente.getInscripciones().size());
    }

    private static void imprimirInscripciones(Campania campania) {
        System.out.println("  " + campania.getCodigo() + ":");
        for (InscripcionCampania inscripcion : campania.getInscripciones()) {
            System.out.println("    " + inscripcion.getResumen());
        }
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
