package com.taller.backend.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DiscordLoginHandoffTest {
    private static final String VERIFIER = "A".repeat(43);
    private static final Map<String, Object> USER = Map.of("activo", true, "token", "test-token");

    @Test
    void canRedeemOnlyOnceWithTheCorrectVerifier() {
        var handoff = new DiscordLoginHandoff();
        String code = handoff.issue(DiscordLoginHandoff.challengeFor(VERIFIER), USER);
        assertNotNull(code);
        assertNull(handoff.redeem(code, "B".repeat(43)));
        assertEquals(USER, handoff.redeem(code, VERIFIER));
        assertNull(handoff.redeem(code, VERIFIER));
    }

    @Test
    void expiresAfterFiveMinutes() {
        var clock = new MutableClock();
        var handoff = new DiscordLoginHandoff(clock);
        String code = handoff.issue(DiscordLoginHandoff.challengeFor(VERIFIER), USER);
        clock.now = clock.now.plusSeconds(300);
        assertNull(handoff.redeem(code, VERIFIER));
    }

    @Test
    void cannotIssueForInactiveUserOrMissingChallenge() {
        var handoff = new DiscordLoginHandoff();
        assertNull(handoff.issue(null, USER));
        assertNull(handoff.issue(DiscordLoginHandoff.challengeFor(VERIFIER),
                Map.of("activo", false, "token", "test")));
        assertNull(handoff.issue(DiscordLoginHandoff.challengeFor(VERIFIER),
                Map.of("activo", true)));
        assertNull(handoff.redeem("invalid", VERIFIER));
    }

    private static class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
