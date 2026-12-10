package com.taller.backend.service;

import java.time.*;
import java.util.*;

final class RendimientoMecanica {
    private RendimientoMecanica() {}
    record Intervalo(LocalDateTime inicio, LocalDateTime fin) {}
    record Objetivos(double serviciosHora, double facturacionHora, double horasSemana, double minimoHoras) {
        Objetivos {
            for (double v : new double[]{serviciosHora, facturacionHora, horasSemana, minimoHoras})
                if (!Double.isFinite(v) || v <= 0) throw new IllegalArgumentException("Objetivo de rendimiento inválido");
        }
    }
    static List<Intervalo> recortar(List<Intervalo> intervalos, LocalDateTime inicio, LocalDateTime fin) {
        if (!fin.isAfter(inicio)) return List.of();
        List<Intervalo> resultado = new ArrayList<>();
        for (Intervalo i : intervalos.stream().filter(x -> x.inicio() != null)
                .sorted(Comparator.comparing(Intervalo::inicio)).toList()) {
            LocalDateTime a = i.inicio().isBefore(inicio) ? inicio : i.inicio();
            LocalDateTime z = i.fin() == null || i.fin().isAfter(fin) ? fin : i.fin();
            if (!z.isAfter(a)) continue;
            if (!resultado.isEmpty() && !a.isAfter(resultado.getLast().fin())) {
                Intervalo ultimo = resultado.removeLast();
                resultado.add(new Intervalo(ultimo.inicio(), z.isAfter(ultimo.fin()) ? z : ultimo.fin()));
            } else resultado.add(new Intervalo(a, z));
        }
        return resultado;
    }
    static long segundos(List<Intervalo> intervalos) {
        return intervalos.stream().mapToLong(i -> Duration.between(i.inicio(), i.fin()).getSeconds()).sum();
    }
    static boolean contiene(List<Intervalo> turnos, LocalDateTime fecha) {
        return fecha != null && turnos.stream().anyMatch(i -> !fecha.isBefore(i.inicio()) && fecha.isBefore(i.fin()));
    }
    // Cada semana tiene su propia meta proporcional al tiempo transcurrido; las horas extra
    // de una semana no compensan automáticamente la falta de actividad de otra.
    static Double constancia(List<Intervalo> turnos, LocalDateTime inicio, LocalDateTime fin, double horasSemana) {
        double objetivo = 0, cumplido = 0;
        for (LocalDateTime a = inicio; a.isBefore(fin); ) {
            LocalDateTime lunes = a.toLocalDate().with(DayOfWeek.MONDAY).plusWeeks(1).atStartOfDay();
            LocalDateTime z = lunes.isBefore(fin) ? lunes : fin;
            double meta = horasSemana * 3600 * Duration.between(a,z).getSeconds() / (7.0*86400);
            objetivo += meta;
            cumplido += Math.min(meta, segundos(recortar(turnos,a,z)));
            a = z;
        }
        return objetivo > 0 ? 100 * cumplido / objetivo : null;
    }
    static Integer puntuacion(long segundos, int servicios, long facturacion, Double constancia, Objetivos o) {
        double horas = segundos / 3600.0;
        if (horas < o.minimoHoras() || constancia == null) return null;
        return (int)Math.round(40 * limitar(servicios / horas / o.serviciosHora())
                + 35 * limitar(facturacion / horas / o.facturacionHora())
                + 25 * limitar(constancia / 100));
    }
    private static double limitar(double valor) { return Math.max(0, Math.min(1, valor)); }
    static String nivel(Integer puntos, long segundos, int servicios) {
        if (puntos == null) return segundos == 0 && servicios == 0 ? "Sin actividad" : "Sin datos suficientes";
        if (puntos >= 90) return "Excelente";
        if (puntos >= 70) return "Bueno";
        if (puntos >= 50) return "Medio";
        return "Bajo";
    }
}
