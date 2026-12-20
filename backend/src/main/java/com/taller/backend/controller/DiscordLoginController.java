package com.taller.backend.controller;

import com.taller.backend.security.DiscordLoginHandoff;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/login/discord")
public class DiscordLoginController {
    private final DiscordLoginHandoff handoff;

    public DiscordLoginController(DiscordLoginHandoff handoff) {
        this.handoff = handoff;
    }

    @GetMapping("/start")
    public void start(@RequestParam String challenge, HttpServletRequest request,
                      HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        if (!DiscordLoginHandoff.validValue(challenge)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        request.getSession(true).setAttribute(DiscordLoginHandoff.CHALLENGE_ATTRIBUTE, challenge);
        response.sendRedirect(request.getContextPath() + "/oauth2/authorization/discord");
    }

    @PostMapping("/exchange")
    public ResponseEntity<Map<String, Object>> exchange(@RequestBody ExchangeRequest request) {
        Map<String, Object> user = handoff.redeem(request.code(), request.verifier());
        if (user == null) {
            return ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(user);
    }

    public record ExchangeRequest(String code, String verifier) {}
}
