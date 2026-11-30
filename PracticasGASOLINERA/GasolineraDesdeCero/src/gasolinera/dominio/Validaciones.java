package gasolinera.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Comprobaciones sencillas compartidas por las clases del dominio. */
final class Validaciones {

    private Validaciones() {
    }

    static String textoObligatorio(String valor, String campo) {
        Objects.requireNonNull(valor, campo + " no puede ser null.");
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío.");
        }
        return limpio;
    }

    static int enteroPositivo(int valor, String campo) {
        if (valor <= 0) {
            throw new IllegalArgumentException(campo + " debe ser positivo.");
        }
        return valor;
    }

    static String textoOpcional(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    static void cantidadPositiva(BigDecimal valor, String campo) {
        Objects.requireNonNull(valor, campo + " no puede ser null.");
        if (valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(campo + " debe ser mayor que cero.");
        }
    }

    /** Criterio común de redondeo monetario: dos decimales y HALF_UP. */
    static BigDecimal redondearImporte(BigDecimal importe) {
        Objects.requireNonNull(importe, "El importe no puede ser null.");
        return importe.setScale(2, RoundingMode.HALF_UP);
    }
}
