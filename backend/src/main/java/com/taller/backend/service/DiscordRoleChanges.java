package com.taller.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Plan de cambios limitado a los roles del taller; nunca reemplaza la lista completa de Discord. */
final class DiscordRoleChanges {
    record Cambio(String roleId, boolean asignar) {
        Cambio inverso() { return new Cambio(roleId, !asignar); }
    }

    private DiscordRoleChanges() {}

    static List<Cambio> planificar(Set<String> actuales, Set<String> gestionados, String destino) {
        if (!gestionados.contains(destino)) {
            throw new IllegalArgumentException("El rol de destino no está autorizado");
        }
        List<Cambio> cambios = new ArrayList<>();
        actuales.stream().filter(gestionados::contains)
                .filter(id -> !id.equals(destino)).sorted()
                .forEach(id -> cambios.add(new Cambio(id, false)));
        if (!actuales.contains(destino)) cambios.add(new Cambio(destino, true));
        return List.copyOf(cambios);
    }
}
