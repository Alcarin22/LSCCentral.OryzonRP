import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import type { FichajeFiltros } from './fichaje.service';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface FichajeTallerResponse {
  abierto: boolean;
  fechaHoraApertura: string | null;
  fechaHoraCierre: string | null;
  minutosAbierto: number | null;
  empleadosActivos: number;
}

export interface TiempoAbiertoResponse {
  minutosAbierto: number;
}

@Injectable({ providedIn: 'root' })
export class FichajeTallerService {
  constructor(private http: HttpClient) {}
  obtenerTiempoAbierto(filtros: FichajeFiltros): Observable<TiempoAbiertoResponse> {
    const params = new HttpParams()
      .set('fechaInicio', filtros.fechaInicio)
      .set('fechaFin', filtros.fechaFin);
    return this.http.get<TiempoAbiertoResponse>(
      `${environment.backendUrl}/api/fichajes/taller/tiempo-abierto`, { params }
    );
  }

  obtenerEstado(): Observable<FichajeTallerResponse> {
    return this.http.get<FichajeTallerResponse>(
      `${environment.backendUrl}/api/fichajes/taller/estado`
    );
  }
}
