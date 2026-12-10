package com.taller.backend.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

// Calcula la unión de intervalos de apertura dentro del periodo solicitado.
// Usa la misma convención de fechas locales que los fichajes existentes.
final class TiempoAperturaTaller {
    private TiempoAperturaTaller() {}

    record Intervalo(LocalDateTime inicio, LocalDateTime fin) {}

    static long calcularMinutos(List<Intervalo> aperturas,
                                LocalDateTime inicio, LocalDateTime fin) {
        if (!fin.isAfter(inicio)) return 0;
        Duration total = Duration.ZERO;
        LocalDateTime inicioTramo = null;
        LocalDateTime finTramo = null;

        for (Intervalo apertura : aperturas.stream()
                .sorted(Comparator.comparing(Intervalo::inicio)).toList()) {
            LocalDateTime desde = apertura.inicio().isBefore(inicio) ? inicio : apertura.inicio();
            LocalDateTime hasta = apertura.fin() == null || apertura.fin().isAfter(fin)
                    ? fin : apertura.fin();
            if (!hasta.isAfter(desde)) continue;

            if (inicioTramo == null) {
                inicioTramo = desde;
                finTramo = hasta;
            } else if (!desde.isAfter(finTramo)) {
                if (hasta.isAfter(finTramo)) finTramo = hasta;
            } else {
                total = total.plus(Duration.between(inicioTramo, finTramo));
                inicioTramo = desde;
                finTramo = hasta;
            }
        }
        if (inicioTramo != null) total = total.plus(Duration.between(inicioTramo, finTramo));
        return total.toMinutes();
    }
}
