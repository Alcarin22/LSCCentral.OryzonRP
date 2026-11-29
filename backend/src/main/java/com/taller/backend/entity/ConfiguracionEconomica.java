package com.taller.backend.entity;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "configuracion_economica")
public class ConfiguracionEconomica {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Column(name = "vigente_desde")
    private LocalDate vigenteDesde;
    @Column(name = "minutos_base")
    private Integer minutosBase;
    @Column(name = "importe_hora_extra", precision = 12, scale = 2)
    private BigDecimal importeHoraExtra;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    public LocalDate getVigenteDesde() { return vigenteDesde; }
    public void setVigenteDesde(LocalDate value) { this.vigenteDesde = value; }

    public Integer getMinutosBase() { return minutosBase; }
    public void setMinutosBase(Integer value) { this.minutosBase = value; }

    public BigDecimal getImporteHoraExtra() { return importeHoraExtra; }
    public void setImporteHoraExtra(BigDecimal value) { this.importeHoraExtra = value; }
}
