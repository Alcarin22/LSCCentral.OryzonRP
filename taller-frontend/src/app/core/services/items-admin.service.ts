import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface ItemAdmin {
  id: number;
  nombre: string;
  precio: number;
}

export interface ItemAdminRequest {
  nombre: string;
  precio: number;
}

@Injectable({ providedIn: 'root' })
export class ItemsAdminService {
  private readonly url = `${environment.backendUrl}/api/admin/items`;

  constructor(private http: HttpClient) {}

  listar(): Observable<ItemAdmin[]> {
    return this.http.get<ItemAdmin[]>(this.url);
  }

  crear(item: ItemAdminRequest): Observable<ItemAdmin> {
    return this.http.post<ItemAdmin>(this.url, item);
  }

  actualizar(id: number, item: ItemAdminRequest): Observable<ItemAdmin> {
    return this.http.put<ItemAdmin>(`${this.url}/${id}`, item);
  }
}
