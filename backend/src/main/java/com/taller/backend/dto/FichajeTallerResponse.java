package com.taller.backend.dto;

public record FichajeTallerResponse(
        boolean abierto,
        String fechaHoraApertura,
        String fechaHoraCierre,
        Integer minutosAbierto,
        long empleadosActivos
) {}
