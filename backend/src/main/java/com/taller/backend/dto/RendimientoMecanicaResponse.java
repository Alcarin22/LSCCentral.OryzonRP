package com.taller.backend.dto;

public record RendimientoMecanicaResponse(
    Integer puntuacion, long minutosMecanica, int servicios, long facturacion,
    Double serviciosHora, Double facturacionHora, Double constancia,
    Double participacion, Integer evolucionPuntos,
    double objetivoServiciosHora, double objetivoFacturacionHora,
    double objetivoHorasSemana, double minimoHoras, int pesoProductividad, int pesoFacturacion, int pesoConstancia
) {}
