package com.taller.backend.entity;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "rangos_ascensos")
public class ReglaAscenso {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Column(name = "origen_id")
    private Long origenId;
    @Column(name = "destino_id")
    private Long destinoId;
    @Column(name = "automatico")
    private Boolean automatico;
    @Column(name = "modo_horas", length = 32)
    private String modoHoras;
    @Column(name = "dias_minimos")
    private Integer diasMinimos;
    @Column(name = "semanas_consecutivas")
    private Integer semanasConsecutivas;
    @Column(name = "minutos_minimos")
    private Integer minutosMinimos;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    public Long getOrigenId() { return origenId; }
    public void setOrigenId(Long value) { this.origenId = value; }

    public Long getDestinoId() { return destinoId; }
    public void setDestinoId(Long value) { this.destinoId = value; }

    public Boolean getAutomatico() { return automatico; }
    public void setAutomatico(Boolean value) { this.automatico = value; }

    public String getModoHoras() { return modoHoras; }
    public void setModoHoras(String value) { this.modoHoras = value; }

    public Integer getDiasMinimos() { return diasMinimos; }
    public void setDiasMinimos(Integer value) { this.diasMinimos = value; }

    public Integer getSemanasConsecutivas() { return semanasConsecutivas; }
    public void setSemanasConsecutivas(Integer value) { this.semanasConsecutivas = value; }

    public Integer getMinutosMinimos() { return minutosMinimos; }
    public void setMinutosMinimos(Integer value) { this.minutosMinimos = value; }
}
