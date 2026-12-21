package com.taller.backend.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Canje efímero de un solo uso, vinculado a la pestaña que inició el login. */
public final class DiscordLoginCodeStore {
    private static final Pattern BASE64URL = Pattern.compile("[A-Za-z0-9_-]{43}");
    private final Map<String, Entrada> pendientes = new HashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock reloj;
    private final Duration duracion;
    private final int limite;

    private record Entrada(String reto, Instant expira, Map<String, Object> usuario) {}

    public DiscordLoginCodeStore() {
        this(Clock.systemUTC(), Duration.ofSeconds(90), 1024);
    }

    DiscordLoginCodeStore(Clock reloj, Duration duracion, int limite) {
        this.reloj = reloj;
        this.duracion = duracion;
        this.limite = limite;
    }

    public static boolean formatoValido(String valor) {
        return valor != null && BASE64URL.matcher(valor).matches();
    }

    static String retoDe(String verificador) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(verificador.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    public synchronized String emitir(String reto, Map<String, Object> usuario) {
        if (!formatoValido(reto) || usuario == null) {
            throw new IllegalArgumentException("Canje de login inválido");
        }
        Instant ahora = reloj.instant();
        pendientes.entrySet().removeIf(entry -> !entry.getValue().expira().isAfter(ahora));
        if (pendientes.size() >= limite) {
            throw new IllegalStateException("Demasiados inicios de sesión pendientes");
        }
        String codigo;
        do {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } while (pendientes.containsKey(codigo));
        pendientes.put(codigo, new Entrada(reto, ahora.plus(duracion),
                Collections.unmodifiableMap(new HashMap<>(usuario))));
        return codigo;
    }

    public synchronized Optional<Map<String, Object>> canjear(String codigo, String verificador) {
        if (!formatoValido(codigo) || !formatoValido(verificador)) return Optional.empty();
        Entrada entrada = pendientes.get(codigo);
        if (entrada == null) return Optional.empty();
        if (!entrada.expira().isAfter(reloj.instant())) {
            pendientes.remove(codigo);
            return Optional.empty();
        }
        if (!MessageDigest.isEqual(entrada.reto().getBytes(StandardCharsets.US_ASCII),
                retoDe(verificador).getBytes(StandardCharsets.US_ASCII))) {
            return Optional.empty();
        }
        pendientes.remove(codigo);
        return Optional.of(entrada.usuario());
    }
}
