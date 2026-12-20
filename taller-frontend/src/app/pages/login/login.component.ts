import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, HostListener, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom, timeout } from 'rxjs';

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
  private static readonly VERIFIER_KEY = 'discord_login_verifier';
  loading = signal(false);

  constructor(
    private router: Router,
    private route: ActivatedRoute,
    private http: HttpClient,
    private sessionService: SessionService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    if (this.route.snapshot.routeConfig?.path === 'login/callback') {
      void this.completeLogin();
    }
  }

  // Si el usuario vuelve atrás desde Discord, el navegador puede restaurar
  // la pantalla anterior desde la caché con el botón todavía deshabilitado.
  @HostListener('window:pageshow', ['$event'])
  onPageShow(event: PageTransitionEvent): void {
    if (event.persisted && this.route.snapshot.routeConfig?.path === 'login') {
      this.loading.set(false);
    }
  }

  async loginWithDiscord(): Promise<void> {
    if (this.loading()) return;
    this.loading.set(true);

    try {
      // El verificador se queda en esta pestaña. Solo su hash sale hacia el backend.
      const verifier = this.toBase64Url(crypto.getRandomValues(new Uint8Array(32)));
      const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
      const challenge = this.toBase64Url(new Uint8Array(digest));
      sessionStorage.setItem(LoginComponent.VERIFIER_KEY, verifier);

      const url = new URL(`${environment.backendUrl}/login/discord/start`);
      url.searchParams.set('challenge', challenge);
      window.location.assign(url.toString());
    } catch {
      this.loading.set(false);
      this.toastService.error('No se pudo iniciar sesión con Discord. Comprueba la conexión e inténtalo de nuevo.');
    }
  }

  private async completeLogin(): Promise<void> {
    this.loading.set(true);
    const params = new URLSearchParams(this.route.snapshot.fragment ?? '');
    const code = params.get('code');
    const error = params.get('error');

    // Elimina inmediatamente el código temporal de la barra y el historial.
    try {
      window.history.replaceState(window.history.state, '', window.location.pathname);
      const verifier = sessionStorage.getItem(LoginComponent.VERIFIER_KEY);
      sessionStorage.removeItem(LoginComponent.VERIFIER_KEY);

      if (error === 'inactive') {
        await this.loginFailed('Tu acceso está desactivado.');
        return;
      }
      if (error === 'denied') {
        await this.loginFailed('No se pudo autorizar el acceso con Discord. Comprueba tu cuenta y rol de empleado.');
        return;
      }
      if (error || !code || !verifier) {
        await this.loginFailed('La solicitud de acceso ha caducado o no es válida. Inicia sesión de nuevo.');
        return;
      }

      const user = await firstValueFrom(this.http.post<SessionEmpleado>(
        `${environment.backendUrl}/login/discord/exchange`,
        { code, verifier }
      ).pipe(timeout(15000)));

      if (!user || !user.token || user.activo !== true) {
        await this.loginFailed('No se pudo validar tu sesión.');
        return;
      }

      this.sessionService.setEmpleado(user);
      this.toastService.success('Sesión iniciada correctamente.');
      await this.router.navigate(['/dashboard'], { replaceUrl: true });
    } catch {
      await this.loginFailed('No se pudo completar el inicio de sesión. Inténtalo de nuevo.');
    } finally {
      this.loading.set(false);
    }
  }

  private async loginFailed(message: string): Promise<void> {
    this.sessionService.logout();
    this.toastService.error(message);
    await this.router.navigate(['/login'], { replaceUrl: true });
  }

  private toBase64Url(bytes: Uint8Array): string {
    return btoa(String.fromCharCode(...bytes))
      .replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  }
}
