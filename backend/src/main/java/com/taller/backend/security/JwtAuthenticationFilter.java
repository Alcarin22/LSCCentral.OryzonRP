package com.taller.backend.security;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.taller.backend.entity.Empleado;
import com.taller.backend.repository.EmpleadoRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final com.taller.backend.repository.RangoPermisoRepository permisos;
    private final EmpleadoRepository empleadoRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            EmpleadoRepository empleadoRepository, com.taller.backend.repository.RangoPermisoRepository permisos
    ) {
        this.jwtService = jwtService; this.permisos = permisos;
        this.empleadoRepository = empleadoRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader(HttpHeaders.AUTHORIZATION);

        /*
         * Si la petición no lleva Bearer token,
         * dejamos que Spring continúe normalmente.
         *
         * Esto es necesario para OAuth2, /login/**,
         * /oauth2/** y endpoints públicos.
         */
        if (
                authorizationHeader == null
                        || !authorizationHeader.startsWith("Bearer ")
        ) {
            filterChain.doFilter(request, response);
            return;
        }

        String token =
                authorizationHeader
                        .substring(7)
                        .trim();

        if (token.isBlank()) {
            SecurityContextHolder.clearContext();

            filterChain.doFilter(request, response);
            return;
        }

        try {

            String discordId =
                    jwtService.obtenerDiscordId(token);

            if (
                    discordId == null
                            || discordId.isBlank()
            ) {
                SecurityContextHolder.clearContext();

                filterChain.doFilter(request, response);
                return;
            }

            Empleado empleado =
                    empleadoRepository
                            .findByDiscordId(discordId)
                            .filter(e ->
                                    Boolean.TRUE.equals(
                                            e.getActivo()
                                    )
                            )
                            .orElse(null);

            if (empleado == null || !PermisosRango.activo(empleado.getRango())) {
                SecurityContextHolder.clearContext();

                filterChain.doFilter(request, response);
                return;
            }

            /*
             * Si existe un Bearer JWT válido, su autenticación
             * tiene prioridad sobre cualquier autenticación
             * previa creada por OAuth2/Spring.
             */
            autenticarEmpleado(
                    request,
                    empleado
            );

        } catch (JWTVerificationException e) {

            SecurityContextHolder.clearContext();

        } catch (Exception e) {

            SecurityContextHolder.clearContext();

            System.err.println(
                    "JWT AUTH ERROR: "
                            + e.getMessage()
            );
        }

        filterChain.doFilter(
                request,
                response
        );
    }

    private void autenticarEmpleado(
            HttpServletRequest request,
            Empleado empleado
    ) {

        List<GrantedAuthority> authorities =
                new ArrayList<>();

        authorities.add(
                new SimpleGrantedAuthority(
                        "ROLE_EMPLEADO"
                )
        );

        if (
                PermisosRango.esAdmin(empleado.getRango())
        ) {

            authorities.add(
                    new SimpleGrantedAuthority(
                            "ROLE_ADMIN"
                    )
            );
        }

        if (PermisosRango.esAdmin(empleado.getRango())) {
            var filas = permisos.findByRangoId(empleado.getRango().getId());
            for (String clave : com.taller.backend.controller.GestionRangosController.CLAVES) {
                if (filas.stream().noneMatch(x -> clave.equals(x.getPermiso()) && !Boolean.TRUE.equals(x.getConcedido()))) authorities.add(new SimpleGrantedAuthority(clave));
            }
        }
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        empleado.getDiscordId(),
                        null,
                        authorities
                );

        authentication.setDetails(
                new WebAuthenticationDetailsSource()
                        .buildDetails(request)
        );

        SecurityContextHolder
                .getContext()
                .setAuthentication(
                        authentication
                );
    }
}