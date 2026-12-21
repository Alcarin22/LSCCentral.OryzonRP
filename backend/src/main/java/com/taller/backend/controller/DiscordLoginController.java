package com.taller.backend.controller;

import com.taller.backend.security.DiscordLoginFlow;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
public class DiscordLoginController {
    private final DiscordLoginFlow flujo;

    public DiscordLoginController(DiscordLoginFlow flujo) {
        this.flujo = flujo;
    }

    @GetMapping("/oauth2/iniciar")
    public void iniciar(@RequestParam(name = "challenge", required = false) String reto,
                        HttpServletRequest request, HttpServletResponse response) throws IOException {
        flujo.iniciar(request, response, reto);
    }

    public record SolicitudCanje(String code, String verifier) {}

    @PostMapping("/api/auth/discord/exchange")
    public ResponseEntity<Map<String, Object>> canjear(@RequestBody SolicitudCanje solicitud) {
        String codigo = solicitud == null ? null : solicitud.code();
        String verificador = solicitud == null ? null : solicitud.verifier();
        return flujo.canjear(codigo, verificador)
                .map(usuario -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(usuario))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .cacheControl(CacheControl.noStore())
                        .body(Map.<String, Object>of("message", "El inicio de sesión ha caducado o no pertenece a esta pestaña. Vuelve a iniciarlo.")));
    }
}
