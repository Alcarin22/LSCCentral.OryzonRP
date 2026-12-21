package com.taller.backend.service;

import java.util.List;
import java.util.Objects;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.taller.backend.dto.EmpleadoAdminResponse;
import com.taller.backend.dto.EmpleadoAdminUpdateRequest;
import com.taller.backend.dto.RangoResponse;
import com.taller.backend.entity.Empleado;
import com.taller.backend.entity.Rango;
import com.taller.backend.entity.RangoAuditoria;
import com.taller.backend.repository.RangoAuditoriaRepository;
import com.taller.backend.repository.EmpleadoRepository;
import com.taller.backend.repository.RangoRepository;

@Service
public class AdministracionEmpleadoService {

    private final EmpleadoRepository empleadoRepository;
    private final RangoRepository rangoRepository;
    private final AscensosService ascensosService;
    private final DiscordRangoService discordRangoService;
    private final RangoAuditoriaRepository auditoria;

    public AdministracionEmpleadoService(
            EmpleadoRepository empleadoRepository,
            RangoRepository rangoRepository,
            AscensosService ascensosService,
            DiscordRangoService discordRangoService,
            RangoAuditoriaRepository auditoria
    ) {
        this.empleadoRepository = empleadoRepository;
        this.rangoRepository = rangoRepository;
        this.ascensosService = ascensosService;
        this.discordRangoService = discordRangoService;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<EmpleadoAdminResponse> listarEmpleados() {
        return empleadoRepository.findAllByOrderByActivoDescNombreAsc()
                .stream()
                .map(this::mapearEmpleado)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RangoResponse> listarRangos() {
        return rangoRepository.findAllByOrderByNivelAscNombreAsc()
                .stream()
                .map(this::mapearRango)
                .toList();
    }

    @Transactional
    public EmpleadoAdminResponse actualizarEmpleado(Long empleadoId, EmpleadoAdminUpdateRequest request, String actorDiscordId) {
        Empleado empleado = empleadoRepository.findByIdForUpdate(empleadoId)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        DiscordRangoService.Plan plan = null;
        if (request.getRangoId() != null && !Objects.equals(request.getRangoId(), empleado.getRango().getId())) {
            Rango rango = rangoRepository.findById(request.getRangoId())
                    .orElseThrow(() -> new DiscordRangoException(HttpStatus.NOT_FOUND, "Rango no encontrado"));
            if (request.getActivo() != null && !Objects.equals(request.getActivo(), empleado.getActivo())) {
                throw new DiscordRangoException(HttpStatus.BAD_REQUEST, "Cambia el estado y el rango del empleado en operaciones separadas.");
            }

            Rango anterior = empleado.getRango();
            plan = discordRangoService.preparar(empleado, rango, actorDiscordId);
            empleado.setRango(rango);

            RangoAuditoria registro = new RangoAuditoria();
            registro.setActorDiscordId(actorDiscordId);
            registro.setAccion("EMPLEADO_RANGO_DISCORD");
            registro.setDetalle("Empleado " + empleado.getDiscordId() + ": " + anterior.getNombre() + " -> " + rango.getNombre());
            registro.setFecha(LocalDateTime.now(ZoneId.of("Europe/Madrid")));
            auditoria.save(registro);
        }

        if (request.getActivo() != null) {
            empleado.setActivo(request.getActivo());
        }

        if (request.getPuedeTrabajarComoSeguridad() != null) {
            empleado.setPuedeTrabajarComoSeguridad(request.getPuedeTrabajarComoSeguridad());
        }


        if (request.getPuedeTasar() != null) {
            empleado.setPuedeTasar(request.getPuedeTasar());
        }

        Empleado actualizado = empleadoRepository.saveAndFlush(empleado);
        EmpleadoAdminResponse response = mapearEmpleado(actualizado);
        // Primero validamos/escribimos en la transacción local (todavía sin commit).
        // Si Discord falla se revierte MySQL; si el commit falla, se intenta revertir Discord.
        if (plan != null) discordRangoService.aplicar(plan);
        return response;
    }

    @Transactional
    public EmpleadoAdminResponse actualizarFechas(Long empleadoId, com.taller.backend.dto.EmpleadoFechasUpdateRequest request) {
        Empleado empleado = empleadoRepository.findByIdForUpdate(empleadoId)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));
        empleado.setFechaContratacion(request.getFechaContratacion());
        empleado.setFechaUltimoAscenso(request.getFechaUltimoAscenso());
        return mapearEmpleado(empleadoRepository.save(empleado));
    }

    private EmpleadoAdminResponse mapearEmpleado(Empleado empleado) {
        EmpleadoAdminResponse response = new EmpleadoAdminResponse();

        response.setId(empleado.getId());
        response.setDiscordId(empleado.getDiscordId());
        response.setNombre(empleado.getNombre());
        response.setActivo(empleado.getActivo());
        response.setPuedeTrabajarComoSeguridad(Boolean.TRUE.equals(empleado.getPuedeTrabajarComoSeguridad()));
        response.setPuedeTasar(Boolean.TRUE.equals(empleado.getPuedeTasar()));
        response.setFechaContratacion(empleado.getFechaContratacion());
        response.setFechaUltimoAscenso(empleado.getFechaUltimoAscenso());

        AscensosService.EvaluacionAscenso ascenso = ascensosService.evaluar(empleado);
        response.setEstadoAscenso(ascenso.estado().name());
        response.setSiguienteRango(ascenso.siguienteRango());
        response.setFechaAscenso(ascenso.fechaAscenso());
        response.setDetalleAscenso(ascenso.detalle());

        if (empleado.getRango() != null) {
            response.setRangoId(empleado.getRango().getId());
            response.setRangoNombre(empleado.getRango().getNombre());
            response.setRangoNivel(empleado.getRango().getNivel());
        }

        return response;
    }

    private RangoResponse mapearRango(Rango rango) {
        RangoResponse response = new RangoResponse();

        response.setId(rango.getId());
        response.setNombre(rango.getNombre());
        response.setNivel(rango.getNivel());

        return response;
    }
}