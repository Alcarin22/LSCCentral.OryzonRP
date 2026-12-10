package com.taller.backend.service;

import com.taller.backend.dto.ConfiguracionRendimientoResponse;
import com.taller.backend.entity.ConfiguracionRendimiento;
import com.taller.backend.entity.RangoAuditoria;
import com.taller.backend.repository.ConfiguracionRendimientoRepository;
import com.taller.backend.repository.RangoAuditoriaRepository;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class ConfiguracionRendimientoService {
    private final ConfiguracionRendimientoRepository repo;
    private final RangoAuditoriaRepository auditoria;
    private final ConfiguracionRendimientoResponse inicial;

    public ConfiguracionRendimientoService(ConfiguracionRendimientoRepository repo, RangoAuditoriaRepository auditoria,
            @Value("${rendimiento.mecanica.servicios-hora:2}") double serviciosHora,
            @Value("${rendimiento.mecanica.facturacion-hora:5000}") double facturacionHora,
            @Value("${rendimiento.mecanica.horas-semana:7}") double horasSemana,
            @Value("${rendimiento.mecanica.minimo-horas:3}") double minimoHoras) {
        this.repo = repo;
        this.auditoria = auditoria;
        this.inicial = new ConfiguracionRendimientoResponse(serviciosHora, facturacionHora, horasSemana, minimoHoras,40,35,25,50,70,90);
        if (!inicial.valida()) throw new IllegalArgumentException("Configuración inicial de rendimiento inválida");
    }
    @Transactional(readOnly = true)
    public ConfiguracionRendimientoResponse actual() {
        return repo.findById(1L).map(ConfiguracionRendimiento::datos).orElse(inicial);
    }
    @Transactional
    public ConfiguracionRendimientoResponse guardar(ConfiguracionRendimientoResponse datos, String actor) {
        if (datos == null || !datos.valida()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Configuración de rendimiento inválida");
        var previo = actual();
        repo.save(new ConfiguracionRendimiento(datos));
        var log = new RangoAuditoria();
        log.setActorDiscordId(actor);
        log.setAccion("RENDIMIENTO_MECANICA_GUARDAR");
        log.setDetalle(previo + " -> " + datos);
        log.setFecha(LocalDateTime.now(ZoneId.of("Europe/Madrid")));
        auditoria.save(log);
        return datos;
    }
}
