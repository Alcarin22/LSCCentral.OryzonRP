package com.taller.backend.controller;

import com.taller.backend.dto.FichajeTallerResponse;
import com.taller.backend.service.FichajeTallerService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fichajes/taller")
public class FichajeTallerController {
    private final FichajeTallerService service;
    public FichajeTallerController(FichajeTallerService service) { this.service = service; }
    @GetMapping("/estado")
    public FichajeTallerResponse estado() { return service.obtenerEstado(); }

    @GetMapping("/tiempo-abierto")
    public TiempoAbiertoResponse tiempoAbierto(
            @RequestParam("fechaInicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam("fechaFin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {
        if (fechaFin.isBefore(fechaInicio) || fechaFin.equals(LocalDate.MAX)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Periodo de fechas no válido");
        }
        return new TiempoAbiertoResponse(service.obtenerMinutosAbierto(fechaInicio, fechaFin));
    }

    public record TiempoAbiertoResponse(long minutosAbierto) {}
}
