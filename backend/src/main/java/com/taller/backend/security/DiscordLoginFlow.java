package com.taller.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** El JWT se entrega exclusivamente mediante un POST de canje, nunca en la URL. */
@Service
public class DiscordLoginFlow {
    private static final String ATRIBUTO_INICIO = DiscordLoginFlow.class.getName() + ".inicio";
    private final DiscordLoginCodeStore codigos = new DiscordLoginCodeStore();
    private final String urlLogin;

    private record Inicio(String reto, Instant expira) {}

    public DiscordLoginFlow(@Value("${frontend.url}") String frontendUrl) {
        // El destino es el frontend fijo de la configuración, no un parámetro de la petición.
        this.urlLogin = frontendUrl.replaceAll("/+$", "") + "/login";
    }

    public void iniciar(HttpServletRequest request, HttpServletResponse response, String reto) throws IOException {
        if (!DiscordLoginCodeStore.formatoValido(reto)) {
            fallar(request, response, "sesion");
            return;
        }
        request.getSession(true).setAttribute(ATRIBUTO_INICIO,
                new Inicio(reto, Instant.now().plusSeconds(900)));
        cabeceras(response);
        response.setStatus(HttpServletResponse.SC_FOUND);
        response.setHeader("Location", request.getContextPath() + "/oauth2/authorization/discord");
    }

    public String consumirInicio(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object dato = session.getAttribute(ATRIBUTO_INICIO);
        session.removeAttribute(ATRIBUTO_INICIO);
        if (dato instanceof Inicio inicio && inicio.expira().isAfter(Instant.now())) return inicio.reto();
        return null;
    }

    public void completar(HttpServletResponse response, String reto, Map<String, Object> usuario) throws IOException {
        if (reto == null) {
            redirigir(response, "discord_error=sesion");
        } else if (usuario == null) {
            redirigir(response, "discord_error=sin_permiso");
        } else if (Boolean.FALSE.equals(usuario.get("activo"))) {
            redirigir(response, "discord_error=inactivo");
        } else {
            String codigo = codigos.emitir(reto, usuario);
            redirigir(response, "discord_code=" + codigo);
        }
    }

    public void fallar(HttpServletRequest request, HttpServletResponse response, String motivo) throws IOException {
        consumirInicio(request);
        // Solo valores fijos controlados por el servidor, sin detalles OAuth sensibles.
        redirigir(response, "discord_error=" + motivo);
    }

    public Optional<Map<String, Object>> canjear(String codigo, String verificador) {
        return codigos.canjear(codigo, verificador);
    }

    private void redirigir(HttpServletResponse response, String fragmento) throws IOException {
        cabeceras(response);
        response.sendRedirect(urlLogin + "#" + fragmento);
    }

    private static void cabeceras(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }
}
