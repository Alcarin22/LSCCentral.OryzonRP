package com.taller.backend.entity;

import jakarta.persistence.*;
import com.taller.backend.dto.ConfiguracionRendimientoResponse;

@Entity
@Table(name = "configuracion_rendimiento")
public class ConfiguracionRendimiento {
    @Id
    private Long id;
    @Column(name = "servicios_hora", nullable = false)
    private Double serviciosHora;
    @Column(name = "facturacion_hora", nullable = false)
    private Double facturacionHora;
    @Column(name = "horas_semana", nullable = false)
    private Double horasSemana;
    @Column(name = "minimo_horas", nullable = false)
    private Double minimoHoras;
    @Column(name = "peso_productividad", nullable = false)
    private Integer pesoProductividad;
    @Column(name = "peso_facturacion", nullable = false)
    private Integer pesoFacturacion;
    @Column(name = "peso_constancia", nullable = false)
    private Integer pesoConstancia;
    @Column(name = "umbral_medio", nullable = false)
    private Integer umbralMedio;
    @Column(name = "umbral_bueno", nullable = false)
    private Integer umbralBueno;
    @Column(name = "umbral_excelente", nullable = false)
    private Integer umbralExcelente;

    protected ConfiguracionRendimiento() {}
    public ConfiguracionRendimiento(ConfiguracionRendimientoResponse datos) {
        id = 1L;
        serviciosHora = datos.serviciosHora();
        facturacionHora = datos.facturacionHora();
        horasSemana = datos.horasSemana();
        minimoHoras = datos.minimoHoras();
        pesoProductividad = datos.pesoProductividad();
        pesoFacturacion = datos.pesoFacturacion();
        pesoConstancia = datos.pesoConstancia();
        umbralMedio = datos.umbralMedio();
        umbralBueno = datos.umbralBueno();
        umbralExcelente = datos.umbralExcelente();
    }
    public ConfiguracionRendimientoResponse datos() {
        return new ConfiguracionRendimientoResponse(serviciosHora, facturacionHora, horasSemana, minimoHoras, pesoProductividad, pesoFacturacion, pesoConstancia, umbralMedio, umbralBueno, umbralExcelente);
    }
}
