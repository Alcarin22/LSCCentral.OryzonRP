package com.taller.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class DiscordLoginFlowTest {
    @Test
    void redirigeAlFrontendYCanjeaSinExponerJwt() throws Exception {
        var flow = new DiscordLoginFlow("https://taller.example/");
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        String verifier = "A".repeat(43);
        flow.iniciar(request, response, DiscordLoginCodeStore.retoDe(verifier));
        assertEquals("/oauth2/authorization/discord", response.getRedirectedUrl());
        String reto = flow.consumirInicio(request);
        assertNotNull(reto);
        assertNull(flow.consumirInicio(request));
        var callback = new MockHttpServletResponse();
        var user = Map.<String, Object>of("id", 1, "activo", true, "token", "jwt-ejemplo");
        flow.completar(callback, reto, user);
        String url = callback.getRedirectedUrl();
        assertNotNull(url);
        assertTrue(url.startsWith("https://taller.example/login#discord_code="));
        assertFalse(url.contains("jwt-ejemplo"));
        String codigo = url.substring(url.indexOf('=') + 1);
        assertTrue(flow.canjear(codigo, "B".repeat(43)).isEmpty());
        assertEquals(user, flow.canjear(codigo, verifier).orElseThrow());
        assertTrue(flow.canjear(codigo, verifier).isEmpty());
    }

    @Test
    void denegadoEInactivoNoProducenCodigo() throws Exception {
        var flow = new DiscordLoginFlow("https://taller.example");
        String reto = DiscordLoginCodeStore.retoDe("A".repeat(43));
        var denegado = new MockHttpServletResponse();
        flow.completar(denegado, reto, null);
        assertEquals("https://taller.example/login#discord_error=sin_permiso", denegado.getRedirectedUrl());
        var inactivo = new MockHttpServletResponse();
        flow.completar(inactivo, reto, Map.of("activo", false));
        assertEquals("https://taller.example/login#discord_error=inactivo", inactivo.getRedirectedUrl());
    }

    @Test
    void falloOAuthRegresaAlLogin() throws Exception {
        var flow = new DiscordLoginFlow("https://taller.example");
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        flow.iniciar(request, response, DiscordLoginCodeStore.retoDe("A".repeat(43)));
        var fallo = new MockHttpServletResponse();
        flow.fallar(request, fallo, "oauth");
        assertEquals("https://taller.example/login#discord_error=oauth", fallo.getRedirectedUrl());
        assertNull(flow.consumirInicio(request));
    }
}
