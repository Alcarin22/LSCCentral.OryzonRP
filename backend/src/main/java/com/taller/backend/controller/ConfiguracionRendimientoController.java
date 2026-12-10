package com.taller.backend.controller;

import com.taller.backend.dto.ConfiguracionRendimientoResponse;
import com.taller.backend.service.ConfiguracionRendimientoService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/rendimiento")
public class ConfiguracionRendimientoController {
    private final ConfiguracionRendimientoService servicio;
    public ConfiguracionRendimientoController(ConfiguracionRendimientoService servicio) { this.servicio = servicio; }
    @GetMapping public ConfiguracionRendimientoResponse consultar() { return servicio.actual(); }
    @PutMapping public ConfiguracionRendimientoResponse guardar(@RequestBody ConfiguracionRendimientoResponse datos, Authentication auth) {
        return servicio.guardar(datos, auth.getName());
    }
}
