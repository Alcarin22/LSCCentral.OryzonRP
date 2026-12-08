package com.taller.backend.dto;

public record PrimaFacturaSemanaResponse(
        Long id,
        String fecha,
        String tipo,
        String matricula,
        Integer total,
        boolean computaPrima
) {}
