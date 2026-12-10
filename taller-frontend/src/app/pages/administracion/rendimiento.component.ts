import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

interface Configuracion {
  serviciosHora: number;
  facturacionHora: number;
  horasSemana: number;
  minimoHoras: number;
  pesoProductividad: number;
  pesoFacturacion: number;
  pesoConstancia: number;
  umbralMedio: number;
  umbralBueno: number;
  umbralExcelente: number;
}
@Component({selector: 'app-rendimiento', standalone: true, imports: [CommonModule, FormsModule],
  templateUrl: './rendimiento.component.html', styleUrls: ['./administracion.component.css', './rendimiento.component.css']})
export class RendimientoComponent implements OnInit {
  private readonly url = environment.backendUrl + '/api/admin/rendimiento';
  datos: Configuracion | null = null;
  guardada: Configuracion | null = null;
  ocupado = false;
  error = '';
  mensaje = '';
  ejemplo = { horas: 12, servicios: 15, facturacion: 44000, constancia: 100 };
  constructor(private http: HttpClient, private cd: ChangeDetectorRef) {}
  ngOnInit(): void { this.cargar(); }
  cargar(): void {
    this.ocupado = true; this.error = ''; this.mensaje = '';
    this.http.get<Configuracion>(this.url).subscribe({next: d => this.recibir(d), error: () => this.fallo('No se pudo cargar la configuración.')});
  }
  private recibir(d: Configuracion): void {
    this.guardada = {...d}; this.datos = {...d}; this.ocupado = false; this.cd.detectChanges();
  }
  private fallo(mensaje: string): void { this.error = mensaje; this.ocupado = false; this.cd.detectChanges(); }
  get sumaPesos(): number { const d = this.datos; return d ? d.pesoProductividad + d.pesoFacturacion + d.pesoConstancia : 0; }
  get valido(): boolean {
    const d = this.datos;
    if (!d) return false;
    const positivo = (v: number, max: number) => Number.isFinite(v) && v > 0 && v <= max;
    const entero = (v: number) => Number.isInteger(v) && v >= 0 && v <= 100;
    return positivo(d.serviciosHora,1000000) && positivo(d.facturacionHora,1000000000) && positivo(d.horasSemana,168) && positivo(d.minimoHoras,744)
      && [d.pesoProductividad,d.pesoFacturacion,d.pesoConstancia,d.umbralMedio,d.umbralBueno,d.umbralExcelente].every(entero)
      && this.sumaPesos === 100 && d.umbralMedio >= 1 && d.umbralMedio < d.umbralBueno && d.umbralBueno < d.umbralExcelente;
  }
  get modificado(): boolean { return JSON.stringify(this.datos) !== JSON.stringify(this.guardada); }
  guardar(): void {
    if (!this.valido || !this.datos || this.ocupado || !this.modificado) return;
    if (!confirm('¿Aplicar estos criterios a todos los empleados de Mecánica? Se recalculará su rendimiento al consultar el Dashboard.')) return;
    this.ocupado = true; this.error = ''; this.mensaje = '';
    this.http.put<Configuracion>(this.url,this.datos).subscribe({next: d => { this.mensaje = 'Configuración guardada correctamente.'; this.recibir(d); },error: () => this.fallo('No se pudo guardar la configuración. Comprueba los valores y los permisos.')});
  }
  deshacer(): void { if (this.guardada) this.datos = {...this.guardada}; this.error = ''; this.mensaje = ''; }
  get simulacionValida(): boolean {
    const e = this.ejemplo;
    return Number.isFinite(e.horas) && e.horas >= 0 && Number.isInteger(e.servicios) && e.servicios >= 0
      && Number.isFinite(e.facturacion) && e.facturacion >= 0 && Number.isFinite(e.constancia) && e.constancia >= 0 && e.constancia <= 100;
  }
  get puntos(): number | null {
    const d = this.datos, e = this.ejemplo;
    if (!d || !this.valido || !this.simulacionValida || e.horas < d.minimoHoras) return null;
    return Math.round(d.pesoProductividad * Math.min(1,e.servicios/e.horas/d.serviciosHora)
      + d.pesoFacturacion * Math.min(1,e.facturacion/e.horas/d.facturacionHora)
      + d.pesoConstancia * e.constancia/100);
  }
  get nivel(): string {
    const d = this.datos, p = this.puntos;
    if (!d || !this.valido || !this.simulacionValida) return 'Datos inválidos';
    if (p === null) return this.ejemplo.horas === 0 && this.ejemplo.servicios === 0 ? 'Sin actividad' : 'Sin datos suficientes';
    return p >= d.umbralExcelente ? 'Excelente' : p >= d.umbralBueno ? 'Bueno' : p >= d.umbralMedio ? 'Medio' : 'Bajo';
  }
}
