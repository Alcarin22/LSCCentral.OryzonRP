package com.taller.backend.service;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class DiscordRoleChangesTest {
    @Test
    void ascensoYDescensoNoModificanRolesAjenos() {
        assertEquals(List.of(new DiscordRoleChanges.Cambio("aprendiz", false),
                        new DiscordRoleChanges.Cambio("mecanico", true)),
                DiscordRoleChanges.planificar(Set.of("aprendiz", "empleado", "otro"),
                        Set.of("aprendiz", "mecanico"), "mecanico"));
        assertEquals(List.of(new DiscordRoleChanges.Cambio("mecanico", false),
                        new DiscordRoleChanges.Cambio("aprendiz", true)),
                DiscordRoleChanges.planificar(Set.of("mecanico", "empleado", "otro"),
                        Set.of("aprendiz", "mecanico"), "aprendiz"));
    }

    @Test
    void limpiaRangosAntiguosInclusoSiDestinoYaExiste() {
        assertEquals(List.of(new DiscordRoleChanges.Cambio("aprendiz", false),
                        new DiscordRoleChanges.Cambio("seguridad", false)),
                DiscordRoleChanges.planificar(Set.of("aprendiz", "seguridad", "mecanico", "otro"),
                        Set.of("aprendiz", "seguridad", "mecanico"), "mecanico"));
    }

    @Test
    void sinCambiosSiYaTieneUnicamenteElRangoCorrecto() {
        assertTrue(DiscordRoleChanges.planificar(Set.of("mecanico", "empleado", "otro"),
                Set.of("aprendiz", "mecanico"), "mecanico").isEmpty());
    }

    @Test
    void bloqueaAsignacionDeUnRolFueraDeLaListaAutorizada() {
        assertThrows(IllegalArgumentException.class, () -> DiscordRoleChanges.planificar(
                Set.of("aprendiz"), Set.of("aprendiz", "mecanico"), "moderador"));
    }
}
