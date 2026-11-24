package com.taller.backend.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "fichajes_taller")
public class FichajeTaller {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "fecha_hora_apertura", nullable = false)
    private LocalDateTime fechaHoraApertura;
    @Column(name = "fecha_hora_cierre")
    private LocalDateTime fechaHoraCierre;
    @Column(name = "minutos_abierto")
    private Integer minutosAbierto;
    public Long getId() { return id; }
    public LocalDateTime getFechaHoraApertura() { return fechaHoraApertura; }
    public void setFechaHoraApertura(LocalDateTime v) { fechaHoraApertura = v; }
    public LocalDateTime getFechaHoraCierre() { return fechaHoraCierre; }
    public void setFechaHoraCierre(LocalDateTime v) { fechaHoraCierre = v; }
    public Integer getMinutosAbierto() { return minutosAbierto; }
    public void setMinutosAbierto(Integer v) { minutosAbierto = v; }
}
