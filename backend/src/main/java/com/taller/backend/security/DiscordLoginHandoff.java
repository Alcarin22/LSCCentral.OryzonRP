package com.taller.backend.security;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Intercambio efímero entre el callback de Discord y Angular.
 * El JWT nunca viaja en una URL; el código requiere el verificador de la pestaña.
 */
@Component
public class DiscordLoginHandoff {
    public static final String CHALLENGE_ATTRIBUTE = DiscordLoginHandoff.class.getName() + ".challenge";
    private static final Duration TTL = Duration.ofMinutes(5);
    private static final int MAX_PENDING = 1000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Clock clock;
    private final Map<String, Pending> pending = new HashMap<>();

    public DiscordLoginHandoff() {
        this(Clock.systemUTC());
    }

    DiscordLoginHandoff(Clock clock) {
        this.clock = clock;
    }

    public static boolean validValue(String value) {
        return value != null && value.matches("[A-Za-z0-9_-]{43}");
    }

    public synchronized String issue(String challenge, Map<String, Object> user) {
        if (!validValue(challenge) || user == null || !Boolean.TRUE.equals(user.get("activo"))
                || !(user.get("token") instanceof String token) || token.isBlank()) {
            return null;
        }
        Instant now = clock.instant();
        removeExpired(now);
        if (pending.size() >= MAX_PENDING) {
            return null;
        }
        String code;
        do {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } while (pending.containsKey(code));
        pending.put(code, new Pending(challenge, new HashMap<>(user), now.plus(TTL)));
        return code;
    }

    public synchronized Map<String, Object> redeem(String code, String verifier) {
        if (!validValue(code) || !validValue(verifier)) {
            return null;
        }
        removeExpired(clock.instant());
        Pending entry = pending.get(code);
        if (entry == null || !MessageDigest.isEqual(
                entry.challenge().getBytes(StandardCharsets.US_ASCII),
                challengeFor(verifier).getBytes(StandardCharsets.US_ASCII))) {
            return null;
        }
        pending.remove(code);
        return entry.user();
    }

    static String challengeFor(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void removeExpired(Instant now) {
        pending.values().removeIf(entry -> !now.isBefore(entry.expiresAt()));
    }

    private record Pending(String challenge, Map<String, Object> user, Instant expiresAt) {}
}
