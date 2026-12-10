import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';

export interface DashboardHoyResponse {
  horaEntrada: string | null;
  fichajeActivo: boolean;
  serviciosRealizadosHoy: number;
  tipoServicio: 'MECANICA' | 'SEGURIDAD' | null;
  ultimoTurnoFecha: string | null;
  ultimoTurnoHoraEntrada: string | null;
  ultimoTurnoHoraSalida: string | null;
  ultimoTurnoMinutos: number | null;
}

export interface DashboardSemanaResponse {
  horasRegistradas: string;
  diasTrabajados: number;
  serviciosCompletados: number;
  primaEstimada: string;
}

export interface RendimientoMecanicaResponse {
  puntuacion: number | null;
  minutosMecanica: number;
  servicios: number;
  facturacion: number;
  serviciosHora: number | null;
  facturacionHora: number | null;
  constancia: number | null;
  participacion: number | null;
  evolucionPuntos: number | null;
  objetivoServiciosHora: number;
  objetivoFacturacionHora: number;
  objetivoHorasSemana: number;
  minimoHoras: number;
  pesoProductividad?: number;
  pesoFacturacion?: number;
  pesoConstancia?: number;
}

export interface DashboardMesResponse {
  horasTotales: string;
  jornadasCompletadas: number;
  serviciosRealizados: number;
  rendimiento: string;
  rendimientoDetalle?: RendimientoMecanicaResponse | null;
}

@Injectable({
  providedIn: 'root'
})
export class DashboardService {

  private readonly baseUrl =
    `${environment.backendUrl}/api/dashboard`;

  constructor(
    private http: HttpClient
  ) {}

  getResumenHoy(): Observable<DashboardHoyResponse> {
    return this.http.get<DashboardHoyResponse>(
      `${this.baseUrl}/hoy`
    );
  }

  getResumenSemana(): Observable<DashboardSemanaResponse> {
    return this.http.get<DashboardSemanaResponse>(
      `${this.baseUrl}/semana`
    );
  }

  getResumenMes(): Observable<DashboardMesResponse> {
    return this.http.get<DashboardMesResponse>(
      `${this.baseUrl}/mes`
    );
  }
}