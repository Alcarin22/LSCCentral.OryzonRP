package com.taller.backend.security;

import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class DiscordLoginCodeStoreTest {
    private static final String VERIFIER = "A".repeat(43);
    private static final String RETO = DiscordLoginCodeStore.retoDe(VERIFIER);
    private static final Map<String, Object> USUARIO = Map.of("id", 1, "token", "ejemplo");

    @Test
    void canjeSoloUnaVezYVinculadoAlVerificador() {
        var store = new DiscordLoginCodeStore();
        String codigo = store.emitir(RETO, USUARIO);
        assertTrue(DiscordLoginCodeStore.formatoValido(codigo));
        assertTrue(store.canjear(codigo, "B".repeat(43)).isEmpty());
        assertEquals(USUARIO, store.canjear(codigo, VERIFIER).orElseThrow());
        assertTrue(store.canjear(codigo, VERIFIER).isEmpty());
    }

    @Test
    void caducidadYLimite() {
        class Reloj extends Clock {
            Instant ahora = Instant.parse("2026-12-21T18:00:00Z");
            public ZoneId getZone() { return ZoneOffset.UTC; }
            public Clock withZone(ZoneId zone) { return this; }
            public Instant instant() { return ahora; }
        }
        var reloj = new Reloj();
        var store = new DiscordLoginCodeStore(reloj, Duration.ofSeconds(90), 1);
        String codigo = store.emitir(RETO, USUARIO);
        assertThrows(IllegalStateException.class, () -> store.emitir(RETO, USUARIO));
        reloj.ahora = reloj.ahora.plusSeconds(90);
        assertTrue(store.canjear(codigo, VERIFIER).isEmpty());
        assertNotNull(store.emitir(RETO, USUARIO));
    }

    @Test
    void peticionesSimultaneasSoloUnaTieneExito() throws Exception {
        var store = new DiscordLoginCodeStore();
        String codigo = store.emitir(RETO, USUARIO);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var uno = pool.submit(() -> store.canjear(codigo, VERIFIER).isPresent());
            var dos = pool.submit(() -> store.canjear(codigo, VERIFIER).isPresent());
            assertNotEquals(uno.get(), dos.get());
        }
    }

    @Test
    void formatoInvalidoSeRechaza() {
        var store = new DiscordLoginCodeStore();
        assertThrows(IllegalArgumentException.class, () -> store.emitir("invalido", USUARIO));
        assertTrue(store.canjear(null, VERIFIER).isEmpty());
        assertTrue(store.canjear("invalido", VERIFIER).isEmpty());
    }
}
