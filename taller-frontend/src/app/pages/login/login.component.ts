import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';

import { environment } from '../../../environments/environment';
import { SessionEmpleado, SessionService } from '../../core/services/session.service';
import { ToastService } from '../../core/services/toast.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {
  private static readonly VERIFIER_KEY = 'lsc.discord.login.verifier';
  readonly loading = signal(false);

  constructor(
    private router: Router,
    private sessionService: SessionService,
    private toastService: ToastService,
    private http: HttpClient,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    // Solo el código efímero viaja en el fragmento. El JWT no aparece en la URL.
    const params = new URLSearchParams(window.location.hash.slice(1));
    const code = params.get('discord_code');
    const error = params.get('discord_error');
    if (!code && !error) return;

    window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search);
    let verifier: string | null = null;
    try {
      verifier = sessionStorage.getItem(LoginComponent.VERIFIER_KEY);
      sessionStorage.removeItem(LoginComponent.VERIFIER_KEY);
    } catch {
      this.toastService.error('No se pudo acceder a los datos del inicio de sesión. Inténtalo de nuevo.');
      return;
    }

    if (error) {
      this.mostrarError(error);
      return;
    }
    if (!code || !verifier || !/^[A-Za-z0-9_-]{43}$/.test(code) || !/^[A-Za-z0-9_-]{43}$/.test(verifier)) {
      this.toastService.error('La solicitud de acceso ha caducado o no pertenece a esta pestaña.');
      return;
    }

    this.loading.set(true);
    this.http.post<SessionEmpleado>(`${environment.backendUrl}/api/auth/discord/exchange`, {
      code, verifier
    }).subscribe({
      next: (user) => {
        this.loading.set(false);
        if (!user || user.activo !== true || !user.token || !user.rango) {
          this.sessionService.logout();
          this.toastService.error('No se pudo validar la sesión.');
          this.cdr.markForCheck();
          return;
        }
        this.sessionService.setEmpleado(user);
        this.toastService.success('Sesión iniciada correctamente.');
        this.router.navigate(['/dashboard'], { replaceUrl: true });
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading.set(false);
        this.toastService.error('No se pudo completar el inicio de sesión. Vuelve a intentarlo.');
        this.cdr.markForCheck();
      }
    });
  }

  async loginWithDiscord(): Promise<void> {
    if (this.loading()) return;
    this.loading.set(true);
    try {
      // Un secreto de 256 bits que nunca sale por la URL vincula el canje a esta pestaña.
      const random = crypto.getRandomValues(new Uint8Array(32));
      const verifier = this.base64Url(random);
      const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
      const challenge = this.base64Url(new Uint8Array(digest));
      sessionStorage.setItem(LoginComponent.VERIFIER_KEY, verifier);

      window.location.assign(
        `${environment.backendUrl}/oauth2/iniciar?challenge=${encodeURIComponent(challenge)}`
      );
    } catch {
      this.loading.set(false);
      this.toastService.error('No se pudo iniciar la autenticación segura con Discord.');
      this.cdr.markForCheck();
    }
  }

  private base64Url(bytes: Uint8Array): string {
    return btoa(String.fromCharCode(...bytes)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  }

  private mostrarError(error: string): void {
    switch (error) {
      case 'inactivo':
        this.sessionService.logout();
        this.toastService.error('Tu acceso está desactivado.');
        break;
      case 'sin_permiso':
        this.toastService.error('Tu usuario no tiene acceso al taller.');
        break;
      case 'sesion':
        this.toastService.error('Tu solicitud de inicio de sesión ha caducado. Inténtalo de nuevo.');
        break;
      case 'oauth':
        this.toastService.error('Discord no ha podido completar la autenticación. Inténtalo de nuevo.');
        break;
      default:
        this.toastService.error('No se pudo completar el inicio de sesión. Vuelve a intentarlo.');
    }
  }
}
