package com.taller.backend.service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;

/** Las líneas de factura guardan el nombre (150 caracteres) y el importe en dólares enteros. */
final class ItemCatalogoValidacion {
    static final int MAX_NOMBRE = 150;
    static final BigDecimal MAX_PRECIO = BigDecimal.valueOf(Integer.MAX_VALUE);

    private ItemCatalogoValidacion() {}

    static String nombre(String nombre) {
        String limpio = nombre == null ? "" : nombre.strip();
        if (limpio.isBlank() || limpio.length() > MAX_NOMBRE || normalizar(limpio).isBlank()
                || limpio.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Introduce un nombre válido de hasta 150 caracteres.");
        }
        return limpio;
    }

    static BigDecimal precio(BigDecimal precio, BigDecimal precioAnterior) {
        if (precio == null || precio.signum() < 0 || precio.compareTo(MAX_PRECIO) > 0) {
            throw new IllegalArgumentException("El precio debe estar entre 0 y 2.147.483.647 dólares.");
        }
        // Permitir renombrar un item antiguo que ya tuviera decimales sin modificar su precio.
        if (precioAnterior != null && precio.compareTo(precioAnterior) == 0) {
            return precioAnterior;
        }
        if (precio.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Introduce un precio en dólares enteros, sin decimales.");
        }
        return precio.setScale(2);
    }

    /** Misma normalización que FacturaService.buscarItem: evita nombres ambiguos en facturación. */
    static String normalizar(String nombre) {
        return Normalizer.normalize(nombre == null ? "" : nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}
