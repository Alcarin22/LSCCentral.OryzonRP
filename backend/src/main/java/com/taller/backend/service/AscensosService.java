package com.taller.backend.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.taller.backend.entity.Empleado;
import com.taller.backend.entity.Fichaje;
import com.taller.backend.repository.FichajeRepository;

@Service
public class AscensosService {

    public enum EstadoAscenso { NINGUNO, REQUISITOS_CUMPLIDOS, ASCENSO_PENDIENTE }

    public record EvaluacionAscenso(EstadoAscenso estado, String siguienteRango, LocalDate fechaAscenso, String detalle) {}

    private static final ZoneId ZONA_MADRID = ZoneId.of("Europe/Madrid");
    private final FichajeRepository fichajeRepository;
    private final com.taller.backend.repository.ReglaAscensoRepository reglas;
    private final com.taller.backend.repository.RangoRepository rangos;

    public AscensosService(FichajeRepository fichajeRepository,
            com.taller.backend.repository.ReglaAscensoRepository reglas,
            com.taller.backend.repository.RangoRepository rangos) {
        this.fichajeRepository = fichajeRepository;
        this.reglas = reglas;
        this.rangos = rangos;
    }

    public EvaluacionAscenso evaluar(Empleado empleado) {
        if (empleado == null || !Boolean.TRUE.equals(empleado.getActivo()) || empleado.getRango() == null) return ninguno();
        var regla = reglas.findByOrigenId(empleado.getRango().getId()).orElse(null);
        if (regla == null) return ninguno();
        var destino = rangos.findById(regla.getDestinoId()).orElse(null);
        if (destino == null || destino.getNivel() <= empleado.getRango().getNivel()
                || destino.getConfiguracion() == null || !Boolean.TRUE.equals(destino.getConfiguracion().getActivo())) return ninguno();
        String nombre = destino.getNombre();
        if (!Boolean.TRUE.equals(regla.getAutomatico())) return new EvaluacionAscenso(EstadoAscenso.NINGUNO, nombre, null, "Ascenso manual");
        LocalDate hoy = LocalDate.now(ZONA_MADRID);
        LocalDate inicio = normalizar(empleado.getRango().getNombre()).equals("aprendiz")
                ? empleado.getFechaContratacion() : empleado.getFechaUltimoAscenso();
        if (inicio == null || inicio.isAfter(hoy)) return new EvaluacionAscenso(EstadoAscenso.NINGUNO, nombre, null, "Falta fecha de referencia válida");
        LocalDate antiguedad = inicio.plusDays(regla.getDiasMinimos());
        int minutos = regla.getMinutosMinimos();
        LocalDate fechaAscenso = null;
        String detalle;
        if ("ACUMULADAS".equals(regla.getModoHoras())) {
            detalle = regla.getDiasMinimos() + " días y " + minutos + " minutos acumulados";
            LocalDate horas = minutos == 0 ? inicio : fechaEnQueAlcanzaMinutos(empleado.getId(), inicio, hoy, minutos);
            if (horas != null && !hoy.isBefore(antiguedad)) fechaAscenso = siguienteLunesEstricto(horas.isAfter(antiguedad) ? horas : antiguedad);
        } else if ("SEMANAS".equals(regla.getModoHoras()) && regla.getSemanasConsecutivas() > 0) {
            detalle = regla.getSemanasConsecutivas() + " semanas consecutivas de " + minutos + " minutos y " + regla.getDiasMinimos() + " días";
            LocalDate semana = inicio.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
            int consecutivas = 0;
            while (!semana.isAfter(hoy)) {
                LocalDate fin = semana.plusDays(6);
                LocalDate corte = fin.isAfter(hoy) ? hoy : fin;
                int trabajados = minutosEntre(empleado.getId(), semana.atStartOfDay(), corte.atTime(LocalTime.MAX));
                consecutivas = trabajados >= minutos ? consecutivas + 1 : 0;
                if (consecutivas >= regla.getSemanasConsecutivas()) {
                    LocalDate lunes = semana.plusWeeks(1);
                    // La semana en curso puede quedar amarilla antes de su cierre.
                    fechaAscenso = antiguedad.isAfter(lunes) ? antiguedad.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)) : lunes;
                    break;
                }
                semana = semana.plusWeeks(1);
            }
        } else return ninguno();
        if (fechaAscenso == null) return new EvaluacionAscenso(EstadoAscenso.NINGUNO, nombre, null, "Requiere " + detalle);
        if (hoy.isBefore(antiguedad) && !"SEMANAS".equals(regla.getModoHoras())) return new EvaluacionAscenso(EstadoAscenso.NINGUNO, nombre, null, "Requiere " + detalle);
        return new EvaluacionAscenso(hoy.isBefore(fechaAscenso) ? EstadoAscenso.REQUISITOS_CUMPLIDOS : EstadoAscenso.ASCENSO_PENDIENTE,
                nombre, fechaAscenso, detalle);
    }

    private LocalDate fechaEnQueAlcanzaMinutos(Long empleadoId, LocalDate inicio, LocalDate fin, int objetivoMinutos) {
        int acumulado = 0;
        List<Fichaje> fichajes = fichajeRepository
                .findByEmpleadoIdAndFechaHoraEntradaBetween(empleadoId, inicio.atStartOfDay(), fin.atTime(LocalTime.MAX))
                .stream()
                .filter(f -> f.getMinutosTrabajados() != null)
                .sorted(java.util.Comparator.comparing(Fichaje::getFechaHoraEntrada))
                .toList();
        for (Fichaje fichaje : fichajes) {
            acumulado += fichaje.getMinutosTrabajados();
            if (acumulado >= objetivoMinutos) return fichaje.getFechaHoraEntrada().toLocalDate();
        }
        return null;
    }

    private int minutosEntre(Long empleadoId, LocalDateTime inicio, LocalDateTime fin) {
        List<Fichaje> fichajes = fichajeRepository.findByEmpleadoIdAndFechaHoraEntradaBetween(empleadoId, inicio, fin);
        return fichajes.stream().map(Fichaje::getMinutosTrabajados).filter(m -> m != null).mapToInt(Integer::intValue).sum();
    }

    private LocalDate siguienteLunesEstricto(LocalDate fecha) {
        return fecha.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    private String normalizar(String valor) {
        return java.text.Normalizer.normalize(valor == null ? "" : valor, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").trim().toLowerCase(Locale.ROOT);
    }

    private EvaluacionAscenso ninguno() { return new EvaluacionAscenso(EstadoAscenso.NINGUNO, null, null, null); }
}
