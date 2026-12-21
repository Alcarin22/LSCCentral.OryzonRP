import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import {
  ItemAdmin,
  ItemAdminRequest,
  ItemsAdminService
} from '../../core/services/items-admin.service';

@Component({
  selector: 'app-items-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './items-admin.component.html',
  styleUrls: ['./administracion.component.css', './items-admin.component.css']
})
export class ItemsAdminComponent implements OnInit {
  readonly maxPrecio = 2147483647;
  readonly items = signal<ItemAdmin[]>([]);
  readonly busqueda = signal('');
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly errorCarga = signal('');
  readonly errorFormulario = signal('');
  readonly mensaje = signal('');
  readonly nuevo = signal(false);
  readonly editandoId = signal<number | null>(null);

  form: { nombre: string; precio: number | null } = { nombre: '', precio: null };
  private original: ItemAdmin | null = null;

  readonly filtrados = computed(() => {
    const consulta = this.normalizar(this.busqueda());
    return this.items().filter(item =>
      !consulta || this.normalizar(item.nombre).includes(consulta)
    );
  });

  constructor(private api: ItemsAdminService) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    if (this.guardando() || this.cargando()) return;
    this.cargando.set(true);
    this.errorCarga.set('');
    this.mensaje.set('');
    this.api.listar().subscribe({
      next: items => {
        this.items.set(this.ordenar(items ?? []));
        this.cargando.set(false);
      },
      error: error => {
        this.cargando.set(false);
        this.errorCarga.set(this.errorDe(error, 'No se pudieron cargar los ítems.'));
      }
    });
  }

  abrirNuevo(): void {
    if (this.guardando() || this.cargando()) return;
    this.limpiarEditor();
    this.nuevo.set(true);
  }

  editar(item: ItemAdmin): void {
    if (this.guardando() || this.cargando()) return;
    if (this.editandoId() === item.id) {
      this.cancelar();
      return;
    }
    this.limpiarEditor();
    this.original = { ...item };
    this.form = { nombre: item.nombre, precio: item.precio };
    this.editandoId.set(item.id);
  }

  cancelar(): void {
    if (!this.guardando()) this.limpiarEditor();
  }

  cambiarBusqueda(valor: string): void {
    this.busqueda.set(valor);
  }

  get nombreValido(): boolean {
    const nombre = this.form.nombre.trim();
    return nombre.length > 0 && nombre.length <= 150 && !!this.normalizar(nombre)
      && !/[\x00-\x1f\x7f-\x9f]/.test(nombre);
  }

  get precioValido(): boolean {
    const precio = this.form.precio;
    return precio !== null && Number.isFinite(precio) && precio >= 0
      && precio <= this.maxPrecio
      && (Number.isInteger(precio) || precio === this.original?.precio);
  }

  get modificado(): boolean {
    return this.nuevo() || (this.original !== null &&
      (this.form.nombre.trim() !== this.original.nombre || this.form.precio !== this.original.precio));
  }

  get duplicado(): boolean {
    const nombre = this.normalizar(this.form.nombre);
    return !!nombre && this.items().some(item =>
      item.id !== this.editandoId() && this.normalizar(item.nombre) === nombre
    );
  }

  get cambiaTarifaLspd(): boolean {
    return this.original !== null
      && this.esKitLspd(this.original.nombre) !== this.esKitLspd(this.form.nombre);
  }

  esKitLspd(nombre: string): boolean {
    const normalizado = this.normalizar(nombre);
    return normalizado.includes('kit') && normalizado.includes('reparacion');
  }

  guardar(): void {
    if (this.guardando() || this.cargando() || !this.nombreValido || !this.precioValido
      || this.duplicado || !this.modificado || this.form.precio === null) return;
    const id = this.editandoId();
    if (id === null && !this.nuevo()) return;
    if (this.cambiaTarifaLspd && !confirm(
      'El nuevo nombre cambia si se aplica la tarifa especial LSPD de $500. ¿Quieres guardar igualmente?'
    )) return;

    const payload: ItemAdminRequest = {
      nombre: this.form.nombre.trim(),
      precio: this.form.precio
    };
    this.guardando.set(true);
    this.errorFormulario.set('');
    this.mensaje.set('');
    const peticion = id === null ? this.api.crear(payload) : this.api.actualizar(id, payload);

    peticion.subscribe({
      next: item => {
        this.items.update(items => this.ordenar([...items.filter(i => i.id !== item.id), item]));
        this.guardando.set(false);
        this.limpiarEditor();
        this.busqueda.set('');
        this.mensaje.set(id === null ? 'Ítem añadido correctamente.' : 'Ítem actualizado correctamente.');
      },
      error: error => {
        this.guardando.set(false);
        this.errorFormulario.set(this.errorDe(error, 'No se pudo guardar el ítem.'));
      }
    });
  }

  private limpiarEditor(): void {
    this.nuevo.set(false);
    this.editandoId.set(null);
    this.original = null;
    this.form = { nombre: '', precio: null };
    this.errorFormulario.set('');
    this.mensaje.set('');
  }

  private ordenar(items: ItemAdmin[]): ItemAdmin[] {
    return [...items].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es', { sensitivity: 'base' }));
  }

  private normalizar(nombre: string): string {
    return nombre.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().trim();
  }

  private errorDe(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 401 || error.status === 403) {
      return 'No tienes permisos para gestionar el catálogo de ítems.';
    }
    return typeof error.error?.message === 'string' ? error.error.message : fallback;
  }
}
