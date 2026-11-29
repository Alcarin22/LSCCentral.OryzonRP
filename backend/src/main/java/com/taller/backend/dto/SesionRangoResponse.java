package com.taller.backend.dto;

public class SesionRangoResponse {

    private boolean accesoAdministracion;
    public boolean isAccesoAdministracion() { return accesoAdministracion; }
    public void setAccesoAdministracion(boolean value) { accesoAdministracion = value; }
    private Long id;
    private String nombre;
    private Integer nivel;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getNivel() {
        return nivel;
    }

    public void setNivel(Integer nivel) {
        this.nivel = nivel;
    }
}