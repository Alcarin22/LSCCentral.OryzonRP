package com.taller.backend.service;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.taller.backend.service.RendimientoMecanica.*;

class RendimientoMecanicaTest {
    private final Objetivos o = new Objetivos(2,5000,7,3);
    private final LocalDateTime lunes = LocalDateTime.of(2026,12,7,0,0);
    @Test void metasCumplidas() { assertEquals(100, puntuacion(36000,20,50000,100.0,o)); }
    @Test void mitadDeMetas() { assertEquals(50, puntuacion(36000,10,25000,50.0,o)); }
    @Test void noCompensarConFacturacionExcesiva() { assertEquals(35,puntuacion(36000,0,500000,0.0,o)); }
    @Test void muestraMinima() { assertNull(puntuacion(10799,100,100000,100.0,o)); }
    @Test void recortarYUnirTurnos() {
        var turnos = recortar(List.of(new Intervalo(lunes.minusHours(1),lunes.plusHours(2)),
            new Intervalo(lunes.plusHours(1),null)),lunes,lunes.plusHours(4));
        assertEquals(14400,segundos(turnos));
        assertTrue(contiene(turnos,lunes)); assertFalse(contiene(turnos,lunes.plusHours(4)));
    }
    @Test void excesoSemanalNoCompensaAusencia() {
        var turnos = List.of(new Intervalo(lunes,lunes.plusHours(14)));
        assertEquals(50.0,constancia(turnos,lunes,lunes.plusWeeks(2),7),0.0001);
    }
    @Test void objetivoProporcional() {
        assertEquals(100.0,constancia(List.of(new Intervalo(lunes,lunes.plusHours(1))),lunes,lunes.plusDays(1),7),0.0001);
    }
    @Test void niveles() {
        assertEquals("Medio",nivel(50,10800,1)); assertEquals("Bueno",nivel(70,10800,1));
        assertEquals("Excelente",nivel(90,10800,1)); assertEquals("Bajo",nivel(49,10800,1));
        assertEquals("Sin actividad",nivel(null,0,0)); assertEquals("Sin datos suficientes",nivel(null,60,0));
    }
}
