package com.taller.backend.service;

import com.taller.backend.entity.*;
import com.taller.backend.repository.*;
import java.math.BigDecimal;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class EconomiaService {
    private final RangoEconomiaRepository tarifas;
    private final ConfiguracionEconomicaRepository globales;
    private final RangoRepository rangos;
    private final RangoAuditoriaRepository auditoria;
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    public EconomiaService(RangoEconomiaRepository tarifas, ConfiguracionEconomicaRepository globales,
            RangoRepository rangos, RangoAuditoriaRepository auditoria) {
        this.tarifas = tarifas; this.globales = globales; this.rangos = rangos; this.auditoria = auditoria;
    }
    public RangoEconomia tarifa(Rango rango, LocalDate fecha) {
        if (rango == null) return null;
        return tarifas.findFirstByRangoIdAndVigenteDesdeLessThanEqualOrderByVigenteDesdeDesc(rango.getId(), fecha).orElse(null);
    }
    public ConfiguracionEconomica global(LocalDate fecha) {
        return globales.findFirstByVigenteDesdeLessThanEqualOrderByVigenteDesdeDesc(fecha).orElse(null);
    }
    public LocalDate siguienteSemana() { return LocalDate.now(ZONA).with(DayOfWeek.MONDAY).plusWeeks(1); }
    private void validar(boolean valido, String mensaje) {
        if (!valido) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
    private boolean dinero(BigDecimal valor) {
        return valor != null && valor.signum() >= 0 && valor.compareTo(new BigDecimal("9999999999.99")) <= 0 && valor.stripTrailingZeros().scale() <= 2;
    }
    @Transactional
    public RangoEconomia programarTarifa(Long id, BigDecimal porcentaje, BigDecimal importe, String actor) {
        Rango rango = rangos.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rango no encontrado"));
        validar(rango.getConfiguracion() != null, "Rango sin configuración");
        boolean seguridad = "SEGURIDAD".equals(rango.getConfiguracion().getDepartamento());
        validar(seguridad ? porcentaje == null && dinero(importe) : importe == null && dinero(porcentaje)
                && porcentaje.compareTo(BigDecimal.valueOf(100)) <= 0 && porcentaje.stripTrailingZeros().scale() <= 0,
                "Tarifa inválida: porcentaje entero de 0 a 100 o importe por hora según departamento");
        LocalDate fecha = siguienteSemana();
        RangoEconomia anterior = tarifa(rango, fecha);
        RangoEconomia fila = anterior != null && fecha.equals(anterior.getVigenteDesde()) ? anterior : new RangoEconomia();
        String previo = anterior == null ? "sin tarifa" : anterior.getPorcentajePrima() + "/" + anterior.getImporteHora();
        fila.setRangoId(id); fila.setVigenteDesde(fecha); fila.setPorcentajePrima(porcentaje); fila.setImporteHora(importe);
        registrar(actor, "ECONOMIA_RANGO", id + " " + fecha + " " + previo + " -> " + porcentaje + "/" + importe);
        return tarifas.save(fila);
    }
    @Transactional
    public ConfiguracionEconomica programarGlobal(Integer minutos, BigDecimal importe, String actor) {
        validar(minutos != null && minutos >= 0 && minutos <= 10080 && dinero(importe), "Configuración global inválida");
        LocalDate fecha = siguienteSemana();
        ConfiguracionEconomica anterior = global(fecha);
        String previo = anterior == null ? "sin configuración" : anterior.getMinutosBase() + "/" + anterior.getImporteHoraExtra();
        ConfiguracionEconomica fila = anterior != null && fecha.equals(anterior.getVigenteDesde()) ? anterior : new ConfiguracionEconomica();
        fila.setVigenteDesde(fecha); fila.setMinutosBase(minutos); fila.setImporteHoraExtra(importe);
        registrar(actor, "ECONOMIA_GLOBAL", fecha + " " + previo + " -> " + minutos + "/" + importe);
        return globales.save(fila);
    }
    private void registrar(String actor, String accion, String detalle) {
        RangoAuditoria registro = new RangoAuditoria();
        registro.setActorDiscordId(actor); registro.setAccion(accion); registro.setDetalle(detalle); registro.setFecha(LocalDateTime.now(ZONA));
        auditoria.save(registro);
    }
}
