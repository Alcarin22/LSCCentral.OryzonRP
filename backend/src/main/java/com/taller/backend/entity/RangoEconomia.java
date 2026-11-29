package com.taller.backend.entity;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "rangos_economia")
public class RangoEconomia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Column(name = "rango_id")
    private Long rangoId;
    @Column(name = "vigente_desde")
    private LocalDate vigenteDesde;
    @Column(name = "porcentaje_prima", precision = 12, scale = 2)
    private BigDecimal porcentajePrima;
    @Column(name = "importe_hora", precision = 12, scale = 2)
    private BigDecimal importeHora;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    public Long getRangoId() { return rangoId; }
    public void setRangoId(Long value) { this.rangoId = value; }

    public LocalDate getVigenteDesde() { return vigenteDesde; }
    public void setVigenteDesde(LocalDate value) { this.vigenteDesde = value; }

    public BigDecimal getPorcentajePrima() { return porcentajePrima; }
    public void setPorcentajePrima(BigDecimal value) { this.porcentajePrima = value; }

    public BigDecimal getImporteHora() { return importeHora; }
    public void setImporteHora(BigDecimal value) { this.importeHora = value; }
}
