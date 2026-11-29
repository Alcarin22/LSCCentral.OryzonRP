package com.taller.backend.controller;
import com.taller.backend.entity.*;
import com.taller.backend.repository.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
@RestController
@RequestMapping("/api/admin/gestion-rangos")
public class GestionRangosController {
 private final RangoRepository rangos; private final RangoConfiguracionRepository configs; private final RangoPermisoRepository permisos; private final RangoAuditoriaRepository audit; private final RangoEconomiaRepository tarifas;
 public GestionRangosController(RangoRepository r,RangoConfiguracionRepository c,RangoPermisoRepository p,RangoAuditoriaRepository a,RangoEconomiaRepository t){rangos=r;configs=c;permisos=p;audit=a;tarifas=t;}
 public static final List<String> CLAVES=List.of("EMPLEADOS","PRIMAS_ADMIN","VEHICULOS_ADMIN","ELIMINAR_FACTURAS","CONVENIOS_ADMIN");
 public record Datos(String nombre,Integer nivel,String departamento,String discordRoleId,Boolean activo,Boolean accesoAdministracion,Map<String,Boolean> permisos){}
 public record Fila(Long id,Datos datos,boolean protegido){}
 private boolean protegido(Rango r){return java.text.Normalizer.normalize(r.getNombre(),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").equalsIgnoreCase("dueno");}
 private Fila fila(Rango r){var c=configs.findById(r.getId()).orElseThrow(); Map<String,Boolean> m=new LinkedHashMap<>(); for(String k:CLAVES)m.put(k,true); for(var x:permisos.findByRangoId(r.getId()))m.put(x.getPermiso(),x.getConcedido()); return new Fila(r.getId(),new Datos(r.getNombre(),r.getNivel(),c.getDepartamento(),c.getDiscordRoleId(),c.getActivo(),c.getAccesoAdministracion(),m),protegido(r));}
 @GetMapping public List<Fila> listar(){return rangos.findAllByOrderByNivelAscNombreAsc().stream().map(this::fila).toList();}
 @PostMapping @Transactional public Fila crear(@RequestBody Datos d,Authentication a){return guardar(null,d,a);}
 @PutMapping("/{id}") @Transactional public Fila editar(@PathVariable Long id,@RequestBody Datos d,Authentication a){return guardar(id,d,a);}
 private void validar(boolean ok,String msg){if(!ok)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,msg);}
 private Fila guardar(Long id,Datos d,Authentication a){
 validar(d.nombre()!=null&&!d.nombre().isBlank()&&d.nombre().length()<=100&&d.nivel()!=null&&d.nivel()>0&&d.nivel()<=10000&&List.of("MECANICA","SEGURIDAD").contains(d.departamento())&&d.activo()!=null&&d.accesoAdministracion()!=null&&d.permisos()!=null&&d.permisos().keySet().equals(new HashSet<>(CLAVES))&&!d.permisos().containsValue(null),"Datos inválidos");
 String discord=d.discordRoleId()==null||d.discordRoleId().isBlank()?null:d.discordRoleId().trim(); validar(discord==null||discord.matches("[0-9]{17,20}"),"ID Discord inválido");
 Rango r=id==null?new Rango():rangos.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
 String previo=id==null?"nuevo":fila(r).toString();
 if(id!=null){var old=configs.findById(id).orElseThrow(); validar(old.getDepartamento().equals(d.departamento()),"No se puede cambiar el departamento de un rango existente"); if(protegido(r)) validar(r.getNombre().equals(d.nombre())&&r.getNivel().equals(d.nivel())&&d.activo()&&d.accesoAdministracion()&&Objects.equals(old.getDiscordRoleId(),discord)&&!d.permisos().containsValue(false),"Dueño protegido");}
 else validar(discord!=null&&!d.activo(),"Crea el rango desactivado con ID Discord y configura su tarifa antes de activarlo");
 if(id!=null&&d.activo()) validar(!tarifas.findFirstByRangoIdAndVigenteDesdeLessThanEqualOrderByVigenteDesdeDesc(id,LocalDate.now(ZoneId.of("Europe/Madrid"))).isEmpty(),"No existe tarifa vigente; espera a su fecha de aplicación");
 r.setNombre(d.nombre().trim());r.setNivel(d.nivel());r=rangos.saveAndFlush(r); var c=configs.findById(r.getId()).orElseGet(RangoConfiguracion::new);c.setRangoId(r.getId());c.setDepartamento(d.departamento());c.setDiscordRoleId(discord);c.setActivo(d.activo());c.setAccesoAdministracion(d.accesoAdministracion());configs.save(c);
 for(String k:CLAVES){var x=permisos.findByRangoId(r.getId()).stream().filter(y->k.equals(y.getPermiso())).findFirst().orElseGet(RangoPermiso::new);x.setRangoId(r.getId());x.setPermiso(k);x.setConcedido(d.permisos().get(k));permisos.save(x);}
 var result=fila(r);var log=new RangoAuditoria();log.setActorDiscordId(a.getName());log.setAccion("RANGO_GUARDAR");log.setDetalle(previo+" -> "+result);log.setFecha(LocalDateTime.now(ZoneId.of("Europe/Madrid")));audit.save(log);return result;
 }
}
