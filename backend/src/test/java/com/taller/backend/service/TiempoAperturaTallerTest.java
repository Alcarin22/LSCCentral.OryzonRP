package com.taller.backend.service;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TiempoAperturaTallerTest {
    private final LocalDateTime lunes = LocalDateTime.of(2026, 12, 7, 0, 0);
    private final LocalDateTime siguienteLunes = lunes.plusDays(7);

    private TiempoAperturaTaller.Intervalo intervalo(LocalDateTime inicio, LocalDateTime fin) {
        return new TiempoAperturaTaller.Intervalo(inicio, fin);
    }

    @Test void sumaAperturasSeparadas() {
        assertEquals(420, TiempoAperturaTaller.calcularMinutos(List.of(
                intervalo(lunes.plusHours(10), lunes.plusHours(14)),
                intervalo(lunes.plusHours(18), lunes.plusHours(21))), lunes, siguienteLunes));
    }

    @Test void recortaAmbosLimitesDeLaSemana() {
        assertEquals(180, TiempoAperturaTaller.calcularMinutos(List.of(
                intervalo(lunes.minusHours(2), lunes.plusHours(1)),
                intervalo(siguienteLunes.minusHours(2), siguienteLunes.plusHours(3))),
                lunes, siguienteLunes));
    }

    @Test void aperturaEnCursoHastaElInstanteConsultado() {
        assertEquals(150, TiempoAperturaTaller.calcularMinutos(List.of(
                intervalo(lunes.plusHours(10), null)), lunes, lunes.plusHours(12).plusMinutes(30)));
    }

    @Test void noDuplicaIntervalosSolapados() {
        assertEquals(300, TiempoAperturaTaller.calcularMinutos(List.of(
                intervalo(lunes.plusHours(3), lunes.plusHours(6)),
                intervalo(lunes.plusHours(1), lunes.plusHours(4))), lunes, siguienteLunes));
    }

    @Test void sinAperturasOFueraDelPeriodo() {
        assertEquals(0, TiempoAperturaTaller.calcularMinutos(List.of(), lunes, siguienteLunes));
        assertEquals(0, TiempoAperturaTaller.calcularMinutos(List.of(
                intervalo(lunes.minusHours(1), lunes),
                intervalo(siguienteLunes, siguienteLunes.plusHours(1))), lunes, siguienteLunes));
        assertEquals(0, TiempoAperturaTaller.calcularMinutos(List.of(), lunes, lunes.minusHours(1)));
    }

    @Test void sumaSegundosAntesDeRedondearAMinutos() {
        assertEquals(1, TiempoAperturaTaller.calcularMinutos(List.of(
                intervalo(lunes, lunes.plusSeconds(40)),
                intervalo(lunes.plusHours(1), lunes.plusHours(1).plusSeconds(40))), lunes, siguienteLunes));
    }
}
