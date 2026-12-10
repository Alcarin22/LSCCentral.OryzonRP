import { ChangeDetectorRef, Component, NgZone, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { FichajeTallerService } from '../../core/services/fichaje-taller.service';

import {
  FichajeService,
  FichajeListado,
  FichajeFiltros
} from '../../core/services/fichaje.service';

@Component({
  selector: 'app-fichajes',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: 'fichajes.component.html',
  styleUrls: ['fichajes.component.css']
})
export class FichajesComponent implements OnInit {
  fichajes: FichajeListado[] = [];

  loading = false;
  error = '';
  minutosTallerAbierto: number | null = null;
  private ultimaBusqueda = 0;

  filtros: FichajeFiltros = {
    fechaInicio: '',
    fechaFin: ''
  };

  fichajeAbiertoId: number | null = null;

  constructor(
    private fichajeService: FichajeService,
    private fichajeTallerService: FichajeTallerService,
    private zone: NgZone,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.setSemanaActual();
  }

  async buscar(): Promise<void> {
    const busqueda = ++this.ultimaBusqueda;
    const filtros = { ...this.filtros };
    this.zone.run(() => {
      this.minutosTallerAbierto = null;
      this.loading = true;
      this.error = '';
      this.cdr.detectChanges();
    });

    if (!filtros.fechaInicio || !filtros.fechaFin || filtros.fechaInicio > filtros.fechaFin) {
      this.zone.run(() => {
        this.fichajes = [];
        this.error = 'Selecciona un intervalo de fechas válido.';
        this.loading = false;
        this.cdr.detectChanges();
      });
      return;
    }

    const [fichajes, tiempo] = await Promise.allSettled([
      firstValueFrom(this.fichajeService.listarFichajes(filtros)),
      firstValueFrom(this.fichajeTallerService.obtenerTiempoAbierto(filtros))
    ]);
    if (busqueda !== this.ultimaBusqueda) return;

    this.zone.run(() => {
      const errores: string[] = [];
      if (fichajes.status === 'fulfilled') {
        this.fichajes = fichajes.value ?? [];
      } else {
        console.error('ERROR CARGANDO FICHAJES:', fichajes.reason);
        this.fichajes = [];
        errores.push('No se pudieron cargar los fichajes.');
      }
      if (tiempo.status === 'fulfilled' && Number.isFinite(tiempo.value.minutosAbierto)) {
        this.minutosTallerAbierto = tiempo.value.minutosAbierto;
      } else {
        errores.push('No se pudo consultar el tiempo de apertura del taller.');
      }
      this.error = errores.join(' ');
      this.loading = false;
      this.cdr.detectChanges();
    });
  }

  limpiar(): void {
    this.setSemanaActual();
  }

  setSemanaActual(): void {
    const hoy = new Date();
    const lunes = this.getLunesSemana(hoy);

    const domingo = new Date(lunes);
    domingo.setDate(lunes.getDate() + 6);

    this.filtros.fechaInicio = this.toInputDate(lunes);
    this.filtros.fechaFin = this.toInputDate(domingo);

    this.buscar();
  }

  setSemanaAnterior(): void {
    const hoy = new Date();
    const lunes = this.getLunesSemana(hoy);

    lunes.setDate(lunes.getDate() - 7);

    const domingo = new Date(lunes);
    domingo.setDate(lunes.getDate() + 6);

    this.filtros.fechaInicio = this.toInputDate(lunes);
    this.filtros.fechaFin = this.toInputDate(domingo);

    this.buscar();
  }

  toggleDetalle(fichaje: FichajeListado): void {
    this.fichajeAbiertoId = this.fichajeAbiertoId === fichaje.id ? null : fichaje.id;
  }

  isFichajeAbierto(fichaje: FichajeListado): boolean {
    return this.fichajeAbiertoId === fichaje.id;
  }

  get totalFichajes(): number {
    return this.fichajes.length;
  }

  get fichajesActivos(): number {
    return this.fichajes.filter(f => f.activo).length;
  }

  get horasTallerAbierto(): string {
    if (this.loading) return '...';
    return this.minutosTallerAbierto === null ? '—' : this.formatearDuracion(this.minutosTallerAbierto);
  }

  get promedioFichaje(): string {
    const fichajesCerrados = this.fichajes.filter(f => !f.activo && f.minutosTrabajados);

    if (!fichajesCerrados.length) {
      return '0h 00m';
    }

    const total = fichajesCerrados.reduce((acc, f) => acc + (f.minutosTrabajados || 0), 0);
    const promedio = Math.round(total / fichajesCerrados.length);

    return this.formatearDuracion(promedio);
  }

  formatearFecha(fecha: string | null): Date | null {
    if (!fecha) return null;
    return new Date(fecha);
  }

  formatearFechaHora(fecha: string | null, incluirSegundos = false): string {
    if (!fecha) return '-';

    const limpio = fecha.trim().replace(' ', 'T');
    const match = limpio.match(/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?/);

    if (!match) return fecha;

    const [, year, month, day, hour, minute, second] = match;
    return incluirSegundos
      ? `${day}/${month}/${year} ${hour}:${minute}:${second ?? '00'}`
      : `${day}/${month}/${year} ${hour}:${minute}`;
  }

  formatearDuracion(minutos: number | null | undefined): string {
    const total = minutos ?? 0;
    const horas = Math.floor(total / 60);
    const mins = total % 60;

    return `${horas}h ${String(mins).padStart(2, '0')}m`;
  }

  getEstadoTexto(fichaje: FichajeListado): string {
    return fichaje.activo ? 'Activo' : 'Finalizado';
  }

  getTipoServicioTexto(fichaje: FichajeListado): string {
    return fichaje.tipoServicio === 'SEGURIDAD' ? 'Seguridad' : 'Mecánica';
  }

  private getLunesSemana(fecha: Date): Date {
    const copia = new Date(fecha);
    const dia = copia.getDay();
    const diff = dia === 0 ? -6 : 1 - dia;

    copia.setDate(copia.getDate() + diff);
    copia.setHours(0, 0, 0, 0);

    return copia;
  }

  private toInputDate(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }
}