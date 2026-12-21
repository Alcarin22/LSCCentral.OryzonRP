package com.taller.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taller.backend.entity.Empleado;
import com.taller.backend.entity.Rango;
import com.taller.backend.repository.EmpleadoRepository;
import com.taller.backend.repository.RangoRepository;
import com.taller.backend.security.PermisosRango;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DiscordRangoService {
    private static final Logger LOG = LoggerFactory.getLogger(DiscordRangoService.class);
    private static final String API = "https://discord.com/api/v10/guilds/";
    private final EmpleadoRepository empleados;
    private final RangoRepository rangos;
    private final String guildId;
    private final String empleadoRoleId;
    private final String token;
    private final Set<String> rolesAutorizados;
    private final RestTemplate http;
    private final ObjectMapper json = new ObjectMapper();

    public DiscordRangoService(EmpleadoRepository empleados, RangoRepository rangos,
            @Value("${discord.guild-id}") String guildId,
            @Value("${discord.empleado-role-id}") String empleadoRoleId,
            @Value("${discord.bot-token:}") String token,
            @Value("${DISCORD_LSC_MANAGED_ROLE_IDS:}") String rolesAutorizados) {
        this.empleados = empleados;
        this.rangos = rangos;
        this.guildId = guildId;
        this.empleadoRoleId = empleadoRoleId;
        this.token = token;
        this.rolesAutorizados = Arrays.stream(rolesAutorizados.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(7000);
        this.http = new RestTemplate(factory);
    }

    public record Plan(String miembroId, String actorId, List<DiscordRoleChanges.Cambio> cambios) {}

    /** Se prepara antes de modificar el empleado en MySQL. No escribe en Discord. */
    public Plan preparar(Empleado empleado, Rango destino, String actorId) {
        Rango anterior = empleado.getRango();
        Empleado actor = empleados.findByDiscordId(actorId)
                .filter(e -> Boolean.TRUE.equals(e.getActivo()) && PermisosRango.esAdmin(e.getRango()))
                .orElseThrow(() -> error(HttpStatus.FORBIDDEN, "No tienes permiso para cambiar rangos."));
        int nivelActor = PermisosRango.prioridad(actor.getRango());
        if (actorId.equals(empleado.getDiscordId()) || protegido(anterior) || protegido(destino)
                || PermisosRango.prioridad(anterior) >= nivelActor
                || PermisosRango.prioridad(destino) >= nivelActor) {
            throw error(HttpStatus.FORBIDDEN, "No puedes modificar tu propio rango, el de Dueño ni rangos iguales o superiores al tuyo.");
        }
        if (!Boolean.TRUE.equals(empleado.getActivo())) {
            throw error(HttpStatus.CONFLICT, "No se puede asignar un rango de Discord a un empleado inactivo.");
        }
        if (!PermisosRango.activo(destino)) {
            throw error(HttpStatus.BAD_REQUEST, "El rango de destino no está activo.");
        }
        if (token == null || token.isBlank() || !idValido(guildId)
                || !idValido(empleadoRoleId) || !idValido(empleado.getDiscordId())
                || rolesAutorizados.isEmpty() || rolesAutorizados.stream().anyMatch(id -> !idValido(id))
                || rolesAutorizados.contains(guildId) || rolesAutorizados.contains(empleadoRoleId)) {
            throw error(HttpStatus.CONFLICT, "Configura DISCORD_LSC_MANAGED_ROLE_IDS con los IDs de los rangos del taller (sin el rol general Empleado).");
        }

        // Los roles sin ID configurado no se modifican. Comprobamos los roles
        // detectables por nombre para evitar que un rango legado revierta el cambio al iniciar sesión.
        Map<String, Rango> rangoPorRol = new HashMap<>();
        List<Rango> sinVincular = new ArrayList<>();
        for (Rango rango : rangos.findAll()) {
            String id = roleId(rango);
            if (id == null) {
                if (PermisosRango.activo(rango) || protegido(rango)) sinVincular.add(rango);
                continue;
            }
            if (!idValido(id) || id.equals(guildId) || id.equals(empleadoRoleId)
                    || rangoPorRol.putIfAbsent(id, rango) != null) {
                throw error(HttpStatus.CONFLICT, "Hay un ID de Discord de rango inválido, repetido o reservado. Revisa Administración → Rangos.");
            }
        }
        String idDestino = roleId(destino);
        if (idDestino == null) {
            throw error(HttpStatus.CONFLICT, "Vincula el rango de destino a su ID de Discord en Administración → Rangos.");
        }
        if (!rolesAutorizados.contains(idDestino)) {
            throw error(HttpStatus.CONFLICT, "El rol de Discord del rango de destino no está autorizado en DISCORD_LSC_MANAGED_ROLE_IDS.");
        }
        Set<String> actuales = leerRoles(empleado.getDiscordId());
        if (!actuales.contains(empleadoRoleId)) {
            throw error(HttpStatus.CONFLICT, "El empleado no tiene el rol general Empleado en Discord.");
        }
        if (!sinVincular.isEmpty()) {
            Map<String, String> nombresRoles = leerNombresRoles();
            for (Rango rango : sinVincular) {
                if (actuales.stream().map(nombresRoles::get).filter(Objects::nonNull)
                        .anyMatch(nombre -> normalizar(nombre).equals(normalizar(rango.getNombre())))) {
                    throw error(HttpStatus.CONFLICT, "El empleado tiene el rol Discord de un rango sin vincular o protegido: " + rango.getNombre() + ".");
                }
            }
        }
        Set<String> gestionados = new HashSet<>();
        for (var entry : rangoPorRol.entrySet()) {
            String id = entry.getKey();
            Rango rango = entry.getValue();
            boolean permitido = !protegido(rango) && PermisosRango.prioridad(rango) < nivelActor
                    && rolesAutorizados.contains(id);
            if (actuales.contains(id) && !permitido) {
                throw error(HttpStatus.FORBIDDEN, "El empleado tiene un rango de Discord protegido, superior o no autorizado: " + rango.getNombre() + ".");
            }
            if (permitido) gestionados.add(id);
        }
        // Exigir que también el rango anterior esté vinculado si está desactivado.
        if (anterior != null && roleId(anterior) == null) {
            throw error(HttpStatus.CONFLICT, "Vincula también el rango anterior a su rol de Discord antes de cambiarlo.");
        }
        return new Plan(empleado.getDiscordId(), actorId,
                DiscordRoleChanges.planificar(actuales, gestionados, idDestino));
    }

    /** Aplica solo PUT/DELETE individuales. Si falla, intenta revertir los cambios parciales. */
    public void aplicar(Plan plan) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("La sincronización requiere una transacción de empleado");
        }
        List<DiscordRoleChanges.Cambio> aplicados = new ArrayList<>();
        try {
            for (var cambio : plan.cambios()) {
                // Incluir la operación antes de enviarla: una respuesta perdida puede ocultar un éxito.
                aplicados.add(cambio);
                modificar(plan, cambio, false);
            }
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK && !aplicados.isEmpty()) {
                        restaurar(plan, aplicados);
                    } else if (status == STATUS_UNKNOWN && !aplicados.isEmpty()) {
                        LOG.error("Resultado de MySQL desconocido para empleado Discord {}. Revisar roles manualmente.", plan.miembroId());
                    }
                }
            });
        } catch (RuntimeException e) {
            boolean restaurado = restaurar(plan, aplicados);
            if (!restaurado) {
                throw error(HttpStatus.BAD_GATEWAY, "Discord no pudo completar o revertir el cambio. El rango en la web no se ha guardado; revisa los roles de Discord antes de reintentar.");
            }
            throw e;
        }
    }

    private boolean restaurar(Plan plan, List<DiscordRoleChanges.Cambio> aplicados) {
        if (aplicados.isEmpty()) return true;
        boolean ok = true;
        Set<String> actuales;
        try {
            actuales = leerRoles(plan.miembroId());
        } catch (RuntimeException e) {
            LOG.error("No se pudieron comprobar los roles para revertir el cambio de {}", plan.miembroId());
            return false;
        }
        for (var cambio : aplicados.reversed()) {
            var inverso = cambio.inverso();
            if (actuales.contains(inverso.roleId()) == inverso.asignar()) continue;
            try {
                modificar(plan, inverso, true);
            } catch (RuntimeException e) {
                ok = false;
                LOG.error("No se pudo revertir el rol {} del empleado {}", inverso.roleId(), plan.miembroId());
            }
        }
        return ok;
    }

    private Set<String> leerRoles(String miembroId) {
        String body;
        try {
            body = http.exchange(url(miembroId), HttpMethod.GET, new HttpEntity<>(headers(null)), String.class).getBody();
        } catch (RestClientException e) {
            throw traducir(e);
        }
        try {
            JsonNode roles = json.readTree(body).get("roles");
            if (roles == null || !roles.isArray()) throw new IllegalStateException();
            Set<String> ids = new HashSet<>();
            for (JsonNode role : roles) {
                if (!role.isTextual() || !idValido(role.asText())) throw new IllegalStateException();
                ids.add(role.asText());
            }
            return ids;
        } catch (Exception e) {
            throw error(HttpStatus.BAD_GATEWAY, "Discord devolvió una lista de roles inválida.");
        }
    }

    private Map<String, String> leerNombresRoles() {
        String body;
        try {
            body = http.exchange(API + guildId + "/roles", HttpMethod.GET,
                    new HttpEntity<>(headers(null)), String.class).getBody();
        } catch (RestClientException e) {
            throw traducir(e);
        }
        try {
            JsonNode roles = json.readTree(body);
            if (roles == null || !roles.isArray()) throw new IllegalStateException();
            Map<String, String> nombres = new HashMap<>();
            for (JsonNode role : roles) {
                String id = role.path("id").asText();
                if (!idValido(id) || !role.path("name").isTextual()) throw new IllegalStateException();
                nombres.put(id, role.get("name").asText());
            }
            return nombres;
        } catch (Exception e) {
            throw error(HttpStatus.BAD_GATEWAY, "Discord devolvió una lista de roles inválida.");
        }
    }

    private void modificar(Plan plan, DiscordRoleChanges.Cambio cambio, boolean reversion) {
        String razon = (reversion ? "LSC Central - reversion de rango" : "LSC Central - cambio de rango")
                + " - admin " + plan.actorId();
        try {
            http.exchange(url(plan.miembroId()) + "/roles/" + cambio.roleId(),
                    cambio.asignar() ? HttpMethod.PUT : HttpMethod.DELETE,
                    new HttpEntity<>(headers(razon)), Void.class);
        } catch (RestClientException e) {
            throw traducir(e);
        }
    }

    private String url(String miembroId) { return API + guildId + "/members/" + miembroId; }

    private HttpHeaders headers(String razon) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, "Bot " + token);
        if (razon != null) headers.set("X-Audit-Log-Reason", razon.replace(" ", "%20"));
        return headers;
    }

    private static String roleId(Rango rango) {
        if (rango == null || rango.getConfiguracion() == null) return null;
        String id = rango.getConfiguracion().getDiscordRoleId();
        return id == null || id.isBlank() ? null : id.trim();
    }

    private static String normalizar(String valor) {
        return Normalizer.normalize(valor == null ? "" : valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private static boolean protegido(Rango rango) {
        return rango != null && "dueno".equals(normalizar(rango.getNombre()));
    }

    private static boolean idValido(String id) { return id != null && id.matches("[0-9]{17,20}"); }

    private static DiscordRangoException error(HttpStatus status, String mensaje) {
        return new DiscordRangoException(status, mensaje);
    }

    private static DiscordRangoException traducir(RestClientException e) {
        int status = e instanceof RestClientResponseException response ? response.getStatusCode().value() : 0;
        return switch (status) {
            case 401, 403 -> error(HttpStatus.BAD_GATEWAY, "Discord no autorizó el cambio. Comprueba el token, Gestionar roles y la jerarquía del bot.");
            case 404 -> error(HttpStatus.CONFLICT, "El miembro o un rol ya no existe en el servidor de Discord.");
            case 429 -> error(HttpStatus.SERVICE_UNAVAILABLE, "Discord ha limitado temporalmente las peticiones. Espera unos segundos y vuelve a intentarlo.");
            default -> error(HttpStatus.BAD_GATEWAY, "No se pudo completar la comunicación con Discord. No se ha guardado el rango en la web.");
        };
    }
}
