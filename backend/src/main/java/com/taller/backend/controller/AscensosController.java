package com.taller.backend.controller;

import com.taller.backend.entity.*;
import com.taller.backend.repository.*;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/ascensos")
public class AscensosController {
    private final ReglaAscensoRepository reglas;
    private final RangoRepository rangos;
    private final RangoAuditoriaRepository auditoria;
    public AscensosController(ReglaAscensoRepository reglas, RangoRepository rangos, RangoAuditoriaRepository auditoria) {
        this.reglas = reglas; this.rangos = rangos; this.auditoria = auditoria;
    }
    public record ReglaRequest(Long destinoId, Boolean automatico, String modoHoras, Integer diasMinimos, Integer semanasConsecutivas, Integer minutosMinimos) {}
    @GetMapping
    public List<ReglaAscenso> consultar() { return reglas.findAll(); }
    @PutMapping("/{origenId}")
    @Transactional
    public ReglaAscenso guardar(@PathVariable Long origenId, @RequestBody ReglaRequest datos, Authentication auth) {
        validar(datos != null && datos.destinoId() != null && datos.automatico() != null, "Faltan datos obligatorios");
        Rango origen = rango(origenId), destino = rango(datos.destinoId());
        validar(destino.getNivel() > origen.getNivel(), "El destino debe tener mayor nivel");
        validar(origen.getConfiguracion() != null && destino.getConfiguracion() != null
            && Boolean.TRUE.equals(origen.getConfiguracion().getActivo()) && Boolean.TRUE.equals(destino.getConfiguracion().getActivo())
            && origen.getConfiguracion().getDepartamento().equals(destino.getConfiguracion().getDepartamento()), "Los rangos deben estar activos y pertenecer al mismo departamento");
        boolean auto = datos.automatico();
        String modo = auto ? datos.modoHoras() : "ACUMULADAS";
        int dias = auto ? entero(datos.diasMinimos(), 0, 36500) : 0;
        int minutos = auto ? entero(datos.minutosMinimos(), 0, 52560000) : 0;
        validar("ACUMULADAS".equals(modo) || "SEMANAS".equals(modo), "Modo de horas inválido");
        int semanas = "SEMANAS".equals(modo) ? entero(datos.semanasConsecutivas(), 1, 520) : 0;
        validar(!"SEMANAS".equals(modo) || minutos <= 10080, "Minutos semanales inválidos");
        ReglaAscenso fila = reglas.findByOrigenId(origenId).orElseGet(ReglaAscenso::new);
        String previo = detalle(fila);
        fila.setOrigenId(origenId); fila.setDestinoId(destino.getId()); fila.setAutomatico(auto);
        fila.setModoHoras(modo); fila.setDiasMinimos(dias); fila.setSemanasConsecutivas(semanas); fila.setMinutosMinimos(minutos);
        registrar(auth, "ASCENSO_GUARDAR", previo + " -> " + detalle(fila));
        return reglas.save(fila);
    }
    @DeleteMapping("/{origenId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void eliminar(@PathVariable Long origenId, Authentication auth) {
        reglas.findByOrigenId(origenId).ifPresent(fila -> { registrar(auth, "ASCENSO_ELIMINAR", detalle(fila)); reglas.delete(fila); });
    }
    private Rango rango(Long id) { return rangos.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rango no encontrado")); }
    private void validar(boolean ok, String mensaje) { if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje); }
    private int entero(Integer valor, int min, int max) { validar(valor != null && valor >= min && valor <= max, "Valor numérico fuera de rango"); return valor; }
    private String detalle(ReglaAscenso r) { return r.getOrigenId()+"/"+r.getDestinoId()+"/"+r.getAutomatico()+"/"+r.getModoHoras()+"/"+r.getDiasMinimos()+"/"+r.getSemanasConsecutivas()+"/"+r.getMinutosMinimos(); }
    private void registrar(Authentication auth, String accion, String detalle) {
        RangoAuditoria a = new RangoAuditoria(); a.setActorDiscordId(auth.getName()); a.setAccion(accion); a.setDetalle(detalle); a.setFecha(LocalDateTime.now(ZoneId.of("Europe/Madrid"))); auditoria.save(a);
    }
}
