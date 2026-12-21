package com.taller.backend.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class ItemCatalogoValidacionTest {
    @Test
    void nombreRecortadoYNormalizacionCompatibleConFacturas() {
        assertEquals("Kit de reparación", ItemCatalogoValidacion.nombre("  Kit de reparación  "));
        assertEquals("kit de reparacion", ItemCatalogoValidacion.normalizar("KIT de Reparación"));
    }

    @Test
    void rechazaNombresInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> ItemCatalogoValidacion.nombre(null));
        assertThrows(IllegalArgumentException.class, () -> ItemCatalogoValidacion.nombre("  "));
        assertThrows(IllegalArgumentException.class, () -> ItemCatalogoValidacion.nombre("x".repeat(151)));
        assertThrows(IllegalArgumentException.class, () -> ItemCatalogoValidacion.nombre("nombre\notro"));
    }

    @Test
    void validaPrecioEnDolaresEnteros() {
        assertEquals(new BigDecimal("800.00"), ItemCatalogoValidacion.precio(new BigDecimal("800"), null));
        assertEquals(new BigDecimal("0.00"), ItemCatalogoValidacion.precio(BigDecimal.ZERO, null));
        assertThrows(IllegalArgumentException.class, () -> ItemCatalogoValidacion.precio(new BigDecimal("-1"), null));
        assertThrows(IllegalArgumentException.class, () -> ItemCatalogoValidacion.precio(new BigDecimal("10.50"), null));
        assertThrows(IllegalArgumentException.class, () -> ItemCatalogoValidacion.precio(new BigDecimal("2147483648"), null));
    }

    @Test
    void permiteRenombrarUnItemAntiguoSinCambiarSuPrecioFraccionario() {
        var existente = new BigDecimal("10.50");
        assertEquals(existente, ItemCatalogoValidacion.precio(new BigDecimal("10.5"), existente));
    }
}
