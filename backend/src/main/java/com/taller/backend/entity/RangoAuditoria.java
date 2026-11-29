package com.taller.backend.entity;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "rangos_auditoria")
public class RangoAuditoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Column(name = "actor_discord_id", length = 32)
    private String actorDiscordId;
    @Column(name = "accion", length = 100)
    private String accion;
    @Column(name = "detalle", columnDefinition = "TEXT")
    private String detalle;
    @Column(name = "fecha")
    private LocalDateTime fecha;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    public String getActorDiscordId() { return actorDiscordId; }
    public void setActorDiscordId(String value) { this.actorDiscordId = value; }

    public String getAccion() { return accion; }
    public void setAccion(String value) { this.accion = value; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String value) { this.detalle = value; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime value) { this.fecha = value; }
}
