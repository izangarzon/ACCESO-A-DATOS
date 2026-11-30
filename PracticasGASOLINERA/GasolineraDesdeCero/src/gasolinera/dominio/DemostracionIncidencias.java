package gasolinera.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Demuestra incidencias abiertas, asignación, cambio de responsable y resolución. */
public final class DemostracionIncidencias {

    private DemostracionIncidencias() {
    }

    public static void main(String[] args) {
        Estacion centro = new Estacion(1, "EST-1", "Estación Centro", "Calle Mayor 1",
                "910000000", LocalDate.of(2020, 1, 1));
        Estacion norte = new Estacion(2, "EST-2", "Estación Norte", "Calle Norte 2",
                "920000000", LocalDate.of(2021, 1, 1));
        Empleado ana = new Empleado(1, "EMP-1", "11111111A", "Ana", "600111111", null,
                LocalDate.of(2022, 1, 1), centro);
        Empleado marta = new Empleado(2, "EMP-2", "22222222B", "Marta", "600222222", null,
                LocalDate.of(2023, 1, 1), centro);
        Empleado luis = new Empleado(3, "EMP-3", "33333333C", "Luis", null,
                "luis@correo.com", LocalDate.of(2024, 1, 1), norte);

        LocalDateTime ahora = LocalDateTime.of(2026, 7, 1, 9, 15);
        Incidencia averia = new Incidencia(1, "INC-001", centro, "El surtidor 3 no dispensa", ahora);
        Incidencia luz = new Incidencia(2, "INC-002", centro, "Luz parpadeante en la tienda", ahora);

        System.out.println("=== Incidencias recién abiertas ===");
        imprimirIncidencia(averia);
        imprimirIncidencia(luz);

        System.out.println("\n=== Reglas comprobadas en el modelo Java ===");
        comprobarFallo(() -> averia.resolver(), "no tiene responsable");
        comprobarFallo(() -> averia.asignarResponsable(luis), "debe trabajar en la estación");

        averia.asignarResponsable(ana);
        imprimirIncidencia(averia);
        averia.asignarResponsable(marta);
        System.out.println("  El responsable cambia, pero sigue habiendo uno solo.");
        imprimirIncidencia(averia);
        averia.resolver();
        imprimirIncidencia(averia);
        comprobarFallo(() -> averia.asignarResponsable(ana), "ya está resuelta");
        comprobarFallo(() -> averia.liberarResponsable(), "ya está resuelta");

        luz.asignarResponsable(ana);
        luz.liberarResponsable();
        imprimirIncidencia(luz);

        if (averia.getEstado() != EstadoIncidencia.RESUELTA
                || averia.getResponsable() != marta
                || luz.getEstado() != EstadoIncidencia.ABIERTA
                || luz.getResponsable() != null) {
            throw new AssertionError("El estado final de las incidencias no es el esperado.");
        }
        System.out.println("Al resolver se conserva quién la atendió: Marta.");
        System.out.println("\nDemostración completada correctamente.");
    }

    private static void imprimirIncidencia(Incidencia incidencia) {
        System.out.println("  " + incidencia.getResumen());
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
