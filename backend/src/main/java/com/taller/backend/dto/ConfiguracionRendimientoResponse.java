package com.taller.backend.dto;

public record ConfiguracionRendimientoResponse(Double serviciosHora, Double facturacionHora, Double horasSemana, Double minimoHoras, Integer pesoProductividad, Integer pesoFacturacion, Integer pesoConstancia, Integer umbralMedio, Integer umbralBueno, Integer umbralExcelente) {
    public boolean valida() {
        if (serviciosHora == null || facturacionHora == null || horasSemana == null || minimoHoras == null
            || pesoProductividad == null || pesoFacturacion == null || pesoConstancia == null
            || umbralMedio == null || umbralBueno == null || umbralExcelente == null) return false;
        return positivo(serviciosHora, 1000000) && positivo(facturacionHora, 1000000000)
            && positivo(horasSemana, 168) && positivo(minimoHoras, 744)
            && pesoValido(pesoProductividad) && pesoValido(pesoFacturacion) && pesoValido(pesoConstancia)
            && pesoProductividad + pesoFacturacion + pesoConstancia == 100
            && umbralMedio >= 1 && umbralMedio < umbralBueno && umbralBueno < umbralExcelente && umbralExcelente <= 100;
    }
    private static boolean positivo(double valor, double maximo) { return Double.isFinite(valor) && valor > 0 && valor <= maximo; }
    private static boolean pesoValido(int valor) { return valor >= 0 && valor <= 100; }
}
