import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface FichajeTallerResponse {
  abierto: boolean;
  fechaHoraApertura: string | null;
  fechaHoraCierre: string | null;
  minutosAbierto: number | null;
  empleadosActivos: number;
}

@Injectable({ providedIn: 'root' })
export class FichajeTallerService {
  constructor(private http: HttpClient) {}
  obtenerEstado(): Observable<FichajeTallerResponse> {
    return this.http.get<FichajeTallerResponse>(
      `${environment.backendUrl}/api/fichajes/taller/estado`
    );
  }
}
