package com.taller.backend.entity;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "rangos_configuracion")
public class RangoConfiguracion {
    @Id
    @Column(name = "rango_id")
    private Long rangoId;
    @Column(name = "departamento", length = 32)
    private String departamento;
    @Column(name = "discord_role_id", length = 32)
    private String discordRoleId;
    @Column(name = "activo")
    private Boolean activo;
    @Column(name = "acceso_administracion")
    private Boolean accesoAdministracion;

    public Long getRangoId() { return rangoId; }
    public void setRangoId(Long value) { this.rangoId = value; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String value) { this.departamento = value; }

    public String getDiscordRoleId() { return discordRoleId; }
    public void setDiscordRoleId(String value) { this.discordRoleId = value; }

    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean value) { this.activo = value; }

    public Boolean getAccesoAdministracion() { return accesoAdministracion; }
    public void setAccesoAdministracion(Boolean value) { this.accesoAdministracion = value; }
}
