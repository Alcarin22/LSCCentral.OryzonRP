package com.taller.backend.entity;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "rangos_permisos")
public class RangoPermiso {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Column(name = "rango_id")
    private Long rangoId;
    @Column(name = "permiso", length = 100)
    private String permiso;
    @Column(name = "concedido")
    private Boolean concedido;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    public Long getRangoId() { return rangoId; }
    public void setRangoId(Long value) { this.rangoId = value; }

    public String getPermiso() { return permiso; }
    public void setPermiso(String value) { this.permiso = value; }

    public Boolean getConcedido() { return concedido; }
    public void setConcedido(Boolean value) { this.concedido = value; }
}
