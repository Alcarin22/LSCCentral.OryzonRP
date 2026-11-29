package com.taller.backend.controller;

import com.taller.backend.entity.*;
import com.taller.backend.repository.*;
import com.taller.backend.service.EconomiaService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/economia")
public class EconomiaController {
    private final EconomiaService servicio;
    private final RangoEconomiaRepository tarifas;
    private final ConfiguracionEconomicaRepository globales;
    public EconomiaController(EconomiaService servicio, RangoEconomiaRepository tarifas, ConfiguracionEconomicaRepository globales) {
        this.servicio = servicio; this.tarifas = tarifas; this.globales = globales;
    }
    public record TarifaRequest(BigDecimal porcentajePrima, BigDecimal importeHora) {}
    public record GlobalRequest(Integer minutosBase, BigDecimal importeHoraExtra) {}
    public record ConfiguracionResponse(LocalDate siguienteSemana, List<RangoEconomia> tarifas, List<ConfiguracionEconomica> globales) {}
    @GetMapping
    public ConfiguracionResponse consultar() { return new ConfiguracionResponse(servicio.siguienteSemana(), tarifas.findAll(), globales.findAll()); }
    @PutMapping("/rangos/{id}")
    public RangoEconomia tarifa(@PathVariable Long id, @RequestBody TarifaRequest datos, Authentication auth) {
        return servicio.programarTarifa(id, datos.porcentajePrima(), datos.importeHora(), auth.getName());
    }
    @PutMapping("/global")
    public ConfiguracionEconomica global(@RequestBody GlobalRequest datos, Authentication auth) {
        return servicio.programarGlobal(datos.minutosBase(), datos.importeHoraExtra(), auth.getName());
    }
}
