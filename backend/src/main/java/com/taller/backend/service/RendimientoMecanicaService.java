package com.taller.backend.service;

import com.taller.backend.dto.RendimientoMecanicaResponse;
import com.taller.backend.entity.*;
import com.taller.backend.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import static com.taller.backend.service.RendimientoMecanica.*;

@Service
public class RendimientoMecanicaService {
    private final FichajeRepository fichajes;
    private final FacturaRepository facturas;
    private final FichajeTallerRepository taller;
    private final ConfiguracionRendimientoService configuracion;

    public RendimientoMecanicaService(FichajeRepository fichajes, FacturaRepository facturas,
            FichajeTallerRepository taller, ConfiguracionRendimientoService configuracion) {
        this.fichajes = fichajes; this.facturas = facturas; this.taller = taller;
        this.configuracion = configuracion;
    }

    public boolean aplica(Empleado e) {
        if (e.getRango() == null) return false;
        var c = e.getRango().getConfiguracion();
        // No aplicar la fórmula nueva a un departamento desconocido o a Seguridad.
        return c != null && "MECANICA".equalsIgnoreCase(c.getDepartamento());
    }
    private record Periodo(long segundos, int servicios, long facturacion, Double constancia, Integer puntos, List<Intervalo> turnos) {}
    public record Evaluacion(String nivel, RendimientoMecanicaResponse detalle) {}

    public Evaluacion evaluar(Empleado e, LocalDateTime ahora) {
        var c = configuracion.actual();
        var objetivos = new Objetivos(c.serviciosHora(), c.facturacionHora(), c.horasSemana(), c.minimoHoras(),
                c.pesoProductividad(), c.pesoFacturacion(), c.pesoConstancia(), c.umbralMedio(), c.umbralBueno(), c.umbralExcelente());
        LocalDateTime inicio = ahora.toLocalDate().withDayOfMonth(1).atStartOfDay();
        LocalDateTime anterior = inicio.minusMonths(1);
        LocalDateTime finAnterior = anterior.plus(Duration.between(inicio, ahora));
        if (finAnterior.isAfter(inicio)) finAnterior = inicio;
        LocalDateTime contratado = e.getFechaContratacion() == null ? null : e.getFechaContratacion().atStartOfDay();
        LocalDateTime desde = contratado != null && contratado.isAfter(inicio) ? contratado : inicio;
        LocalDateTime desdeAnterior = contratado != null && contratado.isAfter(anterior) ? contratado : anterior;
        Periodo actual = periodo(e.getId(), desde, ahora, objetivos);
        Periodo previo = periodo(e.getId(), desdeAnterior, finAnterior, objetivos);
        double horas = actual.segundos() / 3600.0;
        List<Intervalo> aperturas = ahora.isAfter(desde)
                ? recortar(taller.buscarAperturasSolapadas(desde, ahora).stream()
                    .map(f -> new Intervalo(f.getFechaHoraApertura(), f.getFechaHoraCierre())).toList(), desde, ahora)
                : List.of();
        long abierto = segundos(aperturas);
        long cubierto = actual.turnos().stream()
                .mapToLong(t -> segundos(recortar(aperturas,t.inicio(),t.fin()))).sum();
        // No mostrar participación si faltan aperturas durante algún turno registrado.
        Double participacion = abierto > 0 && cubierto == actual.segundos()
                ? 100.0 * actual.segundos()/abierto : null;
        Integer evolucion = actual.puntos() != null && previo.puntos() != null ? actual.puntos()-previo.puntos() : null;
        return new Evaluacion(nivel(actual.puntos(), actual.segundos(), actual.servicios(), objetivos),
            new RendimientoMecanicaResponse(actual.puntos(), actual.segundos()/60, actual.servicios(), actual.facturacion(),
                horas > 0 ? actual.servicios()/horas : null,
                horas > 0 ? actual.facturacion()/horas : null,
                actual.constancia(), participacion, evolucion,
                objetivos.serviciosHora(), objetivos.facturacionHora(), objetivos.horasSemana(), objetivos.minimoHoras(),
                objetivos.pesoProductividad(), objetivos.pesoFacturacion(), objetivos.pesoConstancia()));
    }

    private Periodo periodo(Long id, LocalDateTime inicio, LocalDateTime fin, Objetivos objetivos) {
        if (!fin.isAfter(inicio)) return new Periodo(0,0,0,null,null,List.of());
        List<Intervalo> turnos = recortar(fichajes.buscarTurnosSolapados(id,inicio,fin).stream()
                .filter(f -> f.getTipoServicio() == null || f.getTipoServicio() == TipoServicio.MECANICA)
                .map(f -> new Intervalo(f.getFechaHoraEntrada(), f.getFechaHoraSalida())).toList(), inicio,fin);
        long segundos = segundos(turnos);
        var servicios = facturas.findByIdEmpleadoAndFechaBetweenOrderByFechaAsc(id,inicio,fin).stream()
                .filter(f -> f.getTipo() != null && !"Items".equalsIgnoreCase(f.getTipo().trim()))
                .filter(f -> contiene(turnos, f.getFecha())).toList();
        long total = servicios.stream().map(Factura::getTotal).filter(Objects::nonNull).mapToLong(Integer::longValue).sum();
        Double c = constancia(turnos,inicio,fin,objetivos.horasSemana());
        return new Periodo(segundos, servicios.size(), total, c, puntuacion(segundos,servicios.size(),total,c,objetivos),turnos);
    }
}
