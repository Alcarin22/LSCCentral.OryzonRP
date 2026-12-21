package com.taller.backend.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import com.taller.backend.service.DiscordRangoException;

import org.springframework.web.bind.annotation.*;

import com.taller.backend.dto.EmpleadoAdminResponse;
import com.taller.backend.dto.EmpleadoAdminUpdateRequest;
import com.taller.backend.dto.EmpleadoFechasUpdateRequest;
import com.taller.backend.dto.RangoResponse;
import com.taller.backend.service.AdministracionEmpleadoService;

@RestController
@RequestMapping("/api/admin")
public class AdministracionEmpleadoController {

    private final AdministracionEmpleadoService administracionEmpleadoService;

    public AdministracionEmpleadoController(
            AdministracionEmpleadoService administracionEmpleadoService
    ) {
        this.administracionEmpleadoService = administracionEmpleadoService;
    }

    @GetMapping("/empleados")
    public List<EmpleadoAdminResponse> listarEmpleados() {
        return administracionEmpleadoService.listarEmpleados();
    }

    @GetMapping("/rangos")
    public List<RangoResponse> listarRangos() {
        return administracionEmpleadoService.listarRangos();
    }

    @PutMapping("/empleados/{empleadoId}")
    public EmpleadoAdminResponse actualizarEmpleado(
            @PathVariable Long empleadoId,
            @RequestBody EmpleadoAdminUpdateRequest request,
            Authentication authentication
    ) {
        return administracionEmpleadoService.actualizarEmpleado(empleadoId, request, authentication.getName());
    }
    @ExceptionHandler(DiscordRangoException.class)
    public ResponseEntity<Map<String, String>> errorSincronizacion(DiscordRangoException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("message", e.getMessage()));
    }

    @PutMapping("/empleados/{empleadoId}/fechas")
    public EmpleadoAdminResponse actualizarFechas(
            @PathVariable Long empleadoId,
            @RequestBody EmpleadoFechasUpdateRequest request
    ) {
        return administracionEmpleadoService.actualizarFechas(empleadoId, request);
    }
}
