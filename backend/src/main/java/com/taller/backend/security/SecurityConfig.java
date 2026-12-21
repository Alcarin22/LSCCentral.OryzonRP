package com.taller.backend.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taller.backend.entity.Empleado;
import com.taller.backend.entity.Rango;
import com.taller.backend.repository.EmpleadoRepository;
import com.taller.backend.repository.RangoRepository;

import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;

import org.springframework.security.oauth2.core.user.OAuth2User;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Configuration
public class SecurityConfig {

    private static final Logger LOG = LoggerFactory.getLogger(SecurityConfig.class);

    private final EmpleadoRepository empleadoRepository;
    private final RangoRepository rangoRepository;
    private final OAuth2AuthorizedClientService authorizedClientService;
    private final JwtService jwtService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate;
    private final TransactionTemplate transaccionLogin;
    private final DiscordLoginFlow flujoLogin;

    @Value("${discord.guild-id}")
    private String discordGuildId;

    @Value("${discord.empleado-role-id}")
    private String empleadoRoleId;

    @Value("${discord.encargado-role-id:1254582931465441371}")
    private String encargadoRoleId;

    @Value("${discord.bot-token:}")
    private String discordBotToken;

    @Value("${frontend.url}")
    private String frontendUrl;

    public SecurityConfig(
            EmpleadoRepository empleadoRepository,
            RangoRepository rangoRepository,
            OAuth2AuthorizedClientService authorizedClientService,
            JwtService jwtService,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            PlatformTransactionManager transactionManager,
            DiscordLoginFlow flujoLogin
    ) {
        this.empleadoRepository = empleadoRepository;
        this.rangoRepository = rangoRepository;
        this.authorizedClientService = authorizedClientService;
        this.jwtService = jwtService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.transaccionLogin = new TransactionTemplate(transactionManager);
        this.flujoLogin = flujoLogin;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(7000);
        this.restTemplate = new RestTemplate(factory);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth

                        // CORS preflight
                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // Endpoints públicos
                        .requestMatchers(
                                "/api/health",
                                "/oauth2/**",
                                "/login/**",
                                "/error"
                        ).permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/auth/discord/exchange").permitAll()

                        // Permisos administrativos específicos (JWT)
                        .requestMatchers("/api/admin/empleados/**").hasAuthority("EMPLEADOS")
                        .requestMatchers("/api/admin/primas/**").hasAuthority("PRIMAS_ADMIN")
                        .requestMatchers("/api/admin/vehiculos/**").hasAuthority("VEHICULOS_ADMIN")
                        .requestMatchers(HttpMethod.DELETE,"/api/facturas/**").hasAuthority("ELIMINAR_FACTURAS")
                        .requestMatchers(HttpMethod.POST,"/api/convenios/**").hasAuthority("CONVENIOS_ADMIN")
                        .requestMatchers(HttpMethod.PUT,"/api/convenios/**").hasAuthority("CONVENIOS_ADMIN")
                        .requestMatchers(HttpMethod.DELETE,"/api/convenios/**").hasAuthority("CONVENIOS_ADMIN")
                        // Administración: rangos autorizados
                        .requestMatchers(
                                "/api/admin/**"
                        ).hasAuthority("ROLE_ADMIN")

                        // Resto de la API: empleado autenticado
                        .requestMatchers(
                                "/api/**"
                        ).hasAuthority("ROLE_EMPLEADO")

                        // Todo lo que no esté declarado explícitamente
                        // queda bloqueado por defecto.
                        .anyRequest().denyAll()
                )
                .exceptionHandling(ex -> ex

                        // Sin JWT válido
                        .authenticationEntryPoint(
                                (
                                        request,
                                        response,
                                        authException
                                ) ->
                                        response.sendError(
                                                HttpServletResponse.SC_UNAUTHORIZED
                                        )
                        )

                        // JWT válido, pero sin permisos suficientes
                        .accessDeniedHandler(
                                (
                                        request,
                                        response,
                                        accessDeniedException
                                ) ->
                                        response.sendError(
                                                HttpServletResponse.SC_FORBIDDEN
                                        )
                        )
                )
                .oauth2Login(oauth ->
                        oauth.failureHandler((request, response, exception) -> {
                            // No registrar URL de callback, códigos, tokens ni mensajes del proveedor.
                            String tipo = exception.getClass().getSimpleName();
                            if (exception instanceof OAuth2AuthenticationException oauthError) {
                                String codigo = oauthError.getError().getErrorCode();
                                if (codigo != null && codigo.matches("[a-zA-Z0-9_-]{1,80}")) {
                                    tipo = codigo;
                                }
                            }
                            LOG.warn("Fallo OAuth Discord: {}", tipo);
                            flujoLogin.fallar(request, response, "oauth");
                        }).successHandler(
                                (
                                        request,
                                        response,
                                        authentication
                                ) -> {

                                    String reto = flujoLogin.consumirInicio(request);
                                    if (reto == null) {
                                        flujoLogin.fallar(request, response, "sesion");
                                        return;
                                    }

                                    OAuth2AuthenticationToken oauthToken =
                                            (OAuth2AuthenticationToken)
                                                    authentication;

                                    OAuth2User oauthUser =
                                            (OAuth2User)
                                                    authentication.getPrincipal();

                                    String discordId =
                                            oauthUser.getAttribute(
                                                    "id"
                                            );

                                    String username =
                                            oauthUser.getAttribute(
                                                    "username"
                                            );

                                    String avatar =
                                            oauthUser.getAttribute(
                                                    "avatar"
                                            );

                                    if (
                                            discordId == null
                                                    || discordId.isBlank()
                                    ) {

                                        System.err.println(
                                                "LOGIN DENEGADO: "
                                                        + "no se pudo obtener discordId"
                                        );

                                        flujoLogin.completar(response, reto, null);

                                        return;
                                    }

                                    OAuth2AuthorizedClient client =
                                            authorizedClientService
                                                    .loadAuthorizedClient(
                                                            oauthToken
                                                                    .getAuthorizedClientRegistrationId(),
                                                            oauthToken
                                                                    .getName()
                                                    );

                                    String accessToken =
                                            client != null
                                                    && client.getAccessToken()
                                                    != null
                                                    ? client
                                                            .getAccessToken()
                                                            .getTokenValue()
                                                    : null;

                                    try {
                                        Map<String, Object> user = transaccionLogin.execute(status ->
                                                sincronizarLogin(discordId, username, avatar, accessToken));
                                        flujoLogin.completar(response, reto, user);
                                    } catch (RuntimeException e) {
                                        LOG.error("Error interno al finalizar login Discord: {}", e.getClass().getSimpleName());
                                        flujoLogin.fallar(request, response, "interno");
                                    }
                                }
                        )
                );

        http.addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }

    /**
     * Leemos Discord después de adquirir el mismo bloqueo utilizado por Administración.
     * Así un inicio de sesión concurrente no restaura el rango anterior de un ascenso.
     */
    private Map<String, Object> sincronizarLogin(String discordId, String username, String avatar, String accessToken) {
        Optional<Empleado> existente = empleadoRepository.findByDiscordIdForUpdate(discordId);
        DiscordMemberData memberData = obtenerMiembroDiscordConBot(discordId);

        boolean tieneRolEmpleado = memberData != null && memberData.roleIds().contains(empleadoRoleId);
        if (!tieneRolEmpleado && accessToken != null && !accessToken.isBlank()) {
            tieneRolEmpleado = usuarioTieneRolEmpleadoConOAuth(accessToken);
        }
        if (!tieneRolEmpleado) {
            System.err.println("LOGIN DENEGADO: usuario sin rol Empleado. Discord ID: " + discordId);
            return null;
        }

        Empleado empleado = existente.orElseGet(() -> crearEmpleadoDesdeDiscord(discordId, username));
        actualizarEmpleadoDesdeDiscord(empleado, memberData, username);
        // Un empleado despedido no recibe un JWT aunque conserve el rol de Discord.
        if (!Boolean.TRUE.equals(empleado.getActivo())) {
            Map<String, Object> userInactivo = new HashMap<>();
            userInactivo.put("activo", false);
            return userInactivo;
        }

        return crearRespuestaUsuario(empleado, discordId, username, avatar);
    }

    private DiscordMemberData obtenerMiembroDiscordConBot(
            String discordId
    ) {

        try {

            if (
                    discordBotToken == null
                            || discordBotToken.isBlank()
            ) {

                System.err.println(
                        "DISCORD BOT MEMBER ERROR: "
                                + "discord.bot-token vacío"
                );

                return null;
            }

            String url =
                    "https://discord.com/api/guilds/"
                            + discordGuildId
                            + "/members/"
                            + discordId;

            HttpHeaders headers =
                    new HttpHeaders();

            headers.set(
                    "Authorization",
                    "Bot " + discordBotToken
            );

            ResponseEntity<String> discordResponse =
                    restTemplate.exchange(
                            url,
                            HttpMethod.GET,
                            new HttpEntity<>(
                                    headers
                            ),
                            String.class
                    );

            JsonNode body =
                    objectMapper.readTree(
                            discordResponse.getBody()
                    );

            String nickServidor =
                    null;

            if (
                    body != null
                            && body.has("nick")
                            && !body
                                    .get("nick")
                                    .isNull()
            ) {

                nickServidor =
                        body
                                .get("nick")
                                .asText();
            }

            List<String> roleIds =
                    new ArrayList<>();

            if (
                    body != null
                            && body.has("roles")
                            && body
                                    .get("roles")
                                    .isArray()
            ) {

                for (
                        JsonNode role :
                        body.get("roles")
                ) {

                    roleIds.add(
                            role.asText()
                    );
                }
            }

            return new DiscordMemberData(
                    nickServidor,
                    roleIds
            );

        } catch (
                HttpClientErrorException e
        ) {

            System.err.println(
                    "DISCORD BOT MEMBER ERROR: "
                            + e.getStatusCode()
                            + " - "
                            + e.getResponseBodyAsString()
            );

            return null;

        } catch (
                Exception e
        ) {

            System.err.println(
                    "DISCORD BOT MEMBER ERROR: "
                            + e.getMessage()
            );

            return null;
        }
    }

    private boolean usuarioTieneRolEmpleadoConOAuth(
            String accessToken
    ) {

        try {

            String url =
                    "https://discord.com/api/users/@me/guilds/"
                            + discordGuildId
                            + "/member";

            HttpHeaders headers =
                    new HttpHeaders();

            headers.setBearerAuth(
                    accessToken
            );

            ResponseEntity<String> discordResponse =
                    restTemplate.exchange(
                            url,
                            HttpMethod.GET,
                            new HttpEntity<>(
                                    headers
                            ),
                            String.class
                    );

            JsonNode body =
                    objectMapper.readTree(
                            discordResponse.getBody()
                    );

            return contieneRolEmpleado(
                    body,
                    "OAuth"
            );

        } catch (
                HttpClientErrorException e
        ) {

            System.err.println(
                    "DISCORD OAUTH CHECK ERROR: "
                            + e.getStatusCode()
                            + " - "
                            + e.getResponseBodyAsString()
            );

            return false;

        } catch (
                Exception e
        ) {

            System.err.println(
                    "DISCORD OAUTH CHECK ERROR: "
                            + e.getMessage()
            );

            return false;
        }
    }

    private boolean contieneRolEmpleado(
            JsonNode body,
            String origen
    ) {

        if (
                body == null
                        || !body.has("roles")
        ) {

            System.err.println(
                    "DISCORD "
                            + origen
                            + " CHECK: respuesta sin roles"
            );

            return false;
        }

        JsonNode roles =
                body.get("roles");

        if (!roles.isArray()) {

            System.err.println(
                    "DISCORD "
                            + origen
                            + " CHECK: roles no es array"
            );

            return false;
        }

        for (
                JsonNode role :
                roles
        ) {

            String roleId =
                    role.asText();

            if (
                    empleadoRoleId.equals(
                            roleId
                    )
            ) {

                System.out.println(
                        "DISCORD "
                                + origen
                                + " CHECK: rol Empleado encontrado"
                );

                return true;
            }
        }

        System.err.println(
                "DISCORD "
                        + origen
                        + " CHECK: rol Empleado NO encontrado"
        );

        return false;
    }

    private void actualizarEmpleadoDesdeDiscord(
            Empleado empleado,
            DiscordMemberData memberData,
            String username
    ) {

        String nombreServidor =
                obtenerNombreServidor(
                        memberData,
                        username
                );

        empleado.setNombre(
                nombreServidor
        );

        /*
         * Solo inicializamos el estado para posibles
         * registros antiguos cuyo valor sea null.
         *
         * Nunca reactivamos automáticamente a un empleado
         * que haya sido desactivado desde Administración.
         */
        if (
                empleado.getActivo()
                        == null
        ) {

            empleado.setActivo(
                    true
            );
        }

        Optional<Rango> rangoDiscord =
                detectarRangoDesdeRolesDiscord(
                        memberData
                );

        if (
                rangoDiscord.isPresent()
        ) {

            empleado.setRango(
                    rangoDiscord.get()
            );

        } else if (
                empleado.getRango()
                        == null
        ) {

            Rango rangoDefault =
                    rangoRepository
                            .findByNombre(
                                    "Aprendiz"
                            )
                            .orElseThrow(
                                    () ->
                                            new RuntimeException(
                                                    "No existe el rango Aprendiz"
                                            )
                            );

            empleado.setRango(
                    rangoDefault
            );
        }

        empleadoRepository.save(
                empleado
        );
    }

    private String obtenerNombreServidor(
            DiscordMemberData memberData,
            String username
    ) {

        if (
                memberData != null
                        && memberData.nickServidor()
                        != null
                        && !memberData
                                .nickServidor()
                                .isBlank()
        ) {

            return memberData
                    .nickServidor();
        }

        if (
                username != null
                        && !username.isBlank()
        ) {

            return username;
        }

        return "Empleado";
    }

    private Optional<Rango> detectarRangoDesdeRolesDiscord(
            DiscordMemberData memberData
    ) {

        if (
                memberData == null
                        || memberData
                                .roleIds()
                                .isEmpty()
        ) {

            return Optional.empty();
        }

        Map<String, String> rolesServidor = obtenerRolesServidorConBot();
        return rangoRepository.findAll().stream()
                .filter(PermisosRango::activo)
                .filter(rango -> {
                    String id = rango.getConfiguracion().getDiscordRoleId();
                    if (id != null && !id.isBlank()) return memberData.roleIds().contains(id);
                    return memberData.roleIds().stream().map(rolesServidor::get)
                            .filter(java.util.Objects::nonNull)
                            .anyMatch(nombre -> normalizar(nombre).equals(normalizar(rango.getNombre())));
                })
                .max(Comparator.comparingInt(PermisosRango::prioridad)
                        .thenComparing(r -> !PermisosRango.esAdmin(r))
                        .thenComparing(Rango::getId));
    }

    private Map<String, String> obtenerRolesServidorConBot() {

        Map<String, String> roles =
                new HashMap<>();

        try {

            if (
                    discordBotToken == null
                            || discordBotToken.isBlank()
            ) {

                System.err.println(
                        "DISCORD BOT ROLES ERROR: "
                                + "discord.bot-token vacío"
                );

                return roles;
            }

            String url =
                    "https://discord.com/api/guilds/"
                            + discordGuildId
                            + "/roles";

            HttpHeaders headers =
                    new HttpHeaders();

            headers.set(
                    "Authorization",
                    "Bot " + discordBotToken
            );

            ResponseEntity<String> discordResponse =
                    restTemplate.exchange(
                            url,
                            HttpMethod.GET,
                            new HttpEntity<>(
                                    headers
                            ),
                            String.class
                    );

            JsonNode body =
                    objectMapper.readTree(
                            discordResponse.getBody()
                    );

            if (
                    body != null
                            && body.isArray()
            ) {

                for (
                        JsonNode role :
                        body
                ) {

                    if (
                            role.has("id")
                                    && role.has("name")
                    ) {

                        roles.put(
                                role
                                        .get("id")
                                        .asText(),
                                role
                                        .get("name")
                                        .asText()
                        );
                    }
                }
            }

        } catch (
                HttpClientErrorException e
        ) {

            System.err.println(
                    "DISCORD BOT ROLES ERROR: "
                            + e.getStatusCode()
                            + " - "
                            + e.getResponseBodyAsString()
            );

        } catch (
                Exception e
        ) {

            System.err.println(
                    "DISCORD BOT ROLES ERROR: "
                            + e.getMessage()
            );
        }

        return roles;
    }

    private Empleado crearEmpleadoDesdeDiscord(
            String discordId,
            String username
    ) {

        Rango rangoDefault =
                rangoRepository
                        .findByNombre(
                                "Aprendiz"
                        )
                        .orElseThrow(
                                () ->
                                        new RuntimeException(
                                                "No existe el rango Aprendiz"
                                        )
                        );

        Empleado empleado =
                new Empleado();

        empleado.setDiscordId(
                discordId
        );

        empleado.setNombre(
                username != null
                        && !username.isBlank()
                        ? username
                        : "Empleado"
        );

        empleado.setActivo(
                true
        );

        empleado.setRango(
                rangoDefault
        );

        empleado.setPuedeTrabajarComoSeguridad(
                false
        );

        return empleadoRepository.save(
                empleado
        );
    }

    private Map<String, Object> crearRespuestaUsuario(
            Empleado empleado,
            String discordId,
            String username,
            String avatar
    ) {

        Map<String, Object> rango =
                new HashMap<>();

        rango.put(
                "id",
                empleado
                        .getRango()
                        .getId()
        );

        rango.put(
                "nombre",
                empleado
                        .getRango()
                        .getNombre()
        );

        rango.put(
                "nivel",
                empleado
                        .getRango()
                        .getNivel()
        );

        rango.put("accesoAdministracion", PermisosRango.esAdmin(empleado.getRango()));

        String avatarUrl =
                avatar != null
                        && !avatar.isBlank()
                        ? "https://cdn.discordapp.com/avatars/"
                                + discordId
                                + "/"
                                + avatar
                                + ".png"
                        : "https://cdn.discordapp.com/embed/avatars/0.png";

        Map<String, Object> user =
                new HashMap<>();

        user.put(
                "id",
                empleado.getId()
        );

        user.put(
                "discordId",
                empleado.getDiscordId()
        );

        user.put(
                "nombre",
                empleado.getNombre()
        );

        user.put(
                "activo",
                empleado.getActivo()
        );

        user.put("puedeTasar", Boolean.TRUE.equals(empleado.getPuedeTasar()));

        user.put(
                "puedeTrabajarComoSeguridad",
                Boolean.TRUE.equals(
                        empleado
                                .getPuedeTrabajarComoSeguridad()
                )
        );

        user.put(
                "avatarUrl",
                avatarUrl
        );

        user.put(
                "nickServidor",
                empleado.getNombre()
        );

        user.put(
                "rango",
                rango
        );

        user.put(
                "token",
                jwtService.generarToken(
                        empleado
                )
        );

        return user;
    }

    private String normalizar(
            String value
    ) {

        if (
                value == null
        ) {

            return "";
        }

        return Normalizer
                .normalize(
                        value,
                        Normalizer.Form.NFD
                )
                .replaceAll(
                        "\\p{M}",
                        ""
                )
                .toLowerCase()
                .trim();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOriginPatterns(
                List.of(
                        "http://localhost:4200",
                        frontendUrl,
                        "https://*.vercel.app",
                        "https://lsccentraloryzonrp-production.up.railway.app"
                )
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of("*")
        );

        configuration.setExposedHeaders(
                List.of("*")
        );

        configuration.setAllowCredentials(
                true
        );

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }

    private record DiscordMemberData(
            String nickServidor,
            List<String> roleIds
    ) {
    }
}