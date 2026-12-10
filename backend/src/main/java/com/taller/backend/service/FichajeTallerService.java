package com.taller.backend.service;

import com.taller.backend.dto.FichajeTallerResponse;
import com.taller.backend.entity.FichajeTaller;
import com.taller.backend.repository.FichajeRepository;
import com.taller.backend.repository.FichajeTallerRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class FichajeTallerService {
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private final JdbcTemplate jdbc;
    private final FichajeRepository fichajes;
    private final FichajeTallerRepository taller;

    public FichajeTallerService(JdbcTemplate jdbc, FichajeRepository fichajes,
                               FichajeTallerRepository taller) {
        this.jdbc = jdbc;
        this.fichajes = fichajes;
        this.taller = taller;
    }

    // Debe llamarse dentro de la transaccion del fichaje individual.
    // Serializa las entradas/salidas concurrentes entre todos los empleados.
    public void bloquearOperaciones() {
        jdbc.queryForObject("SELECT id FROM fichaje_taller_control WHERE id = 1 FOR UPDATE", Long.class);
    }

    public void sincronizar(LocalDateTime ahora) {
        long activos = fichajes.countByFechaHoraSalidaIsNull();
        FichajeTaller abierto = taller.findFirstByFechaHoraCierreIsNullOrderByFechaHoraAperturaDesc().orElse(null);
        if (activos > 0 && abierto == null) {
            // Si ya había empleados fichados antes de instalar esta funcionalidad,
            // la apertura se reconstruye a partir del primer fichaje activo.
            LocalDateTime inicio = fichajes.findFirstByFechaHoraSalidaIsNullOrderByFechaHoraEntradaAsc()
                    .orElseThrow().getFechaHoraEntrada();
            FichajeTaller nuevo = new FichajeTaller();
            nuevo.setFechaHoraApertura(inicio);
            taller.save(nuevo);
        } else if (activos == 0 && abierto != null) {
            abierto.setFechaHoraCierre(ahora);
            abierto.setMinutosAbierto((int) Math.max(0,
                    Duration.between(abierto.getFechaHoraApertura(), ahora).toMinutes()));
            taller.save(abierto);
        }
    }

    public long obtenerMinutosAbierto(LocalDate fechaInicio, LocalDate fechaFin) {
        LocalDateTime inicio = fechaInicio.atStartOfDay();
        LocalDateTime fin = fechaFin.plusDays(1).atStartOfDay();
        LocalDateTime ahora = LocalDateTime.now(ZONA);
        if (fin.isAfter(ahora)) fin = ahora;
        if (!fin.isAfter(inicio)) return 0;

        return TiempoAperturaTaller.calcularMinutos(
                taller.buscarAperturasSolapadas(inicio, fin).stream()
                        .map(f -> new TiempoAperturaTaller.Intervalo(
                                f.getFechaHoraApertura(), f.getFechaHoraCierre()))
                        .toList(), inicio, fin);
    }

    public FichajeTallerResponse obtenerEstado() {
        FichajeTaller ultimo = taller.findFirstByOrderByFechaHoraAperturaDesc().orElse(null);
        long activos = fichajes.countByFechaHoraSalidaIsNull();
        if (ultimo == null) return new FichajeTallerResponse(false, null, null, null, activos);
        boolean abierto = ultimo.getFechaHoraCierre() == null;
        return new FichajeTallerResponse(abierto,
                ultimo.getFechaHoraApertura().toString(),
                abierto ? null : ultimo.getFechaHoraCierre().toString(),
                abierto ? (int) Math.max(0, Duration.between(
                        ultimo.getFechaHoraApertura(), LocalDateTime.now(ZONA)).toMinutes())
                        : ultimo.getMinutosAbierto(), activos);
    }
}
