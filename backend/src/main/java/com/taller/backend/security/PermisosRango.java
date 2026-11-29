package com.taller.backend.security;
import com.taller.backend.entity.Rango;
public final class PermisosRango {
    private PermisosRango() {}
    public static int prioridad(Rango rango) { return rango == null || rango.getNivel() == null ? 0 : rango.getNivel(); }
    public static boolean activo(Rango rango) { return rango != null && rango.getConfiguracion() != null && Boolean.TRUE.equals(rango.getConfiguracion().getActivo()); }
    public static boolean esAdmin(Rango rango) { return activo(rango) && Boolean.TRUE.equals(rango.getConfiguracion().getAccesoAdministracion()); }
}
