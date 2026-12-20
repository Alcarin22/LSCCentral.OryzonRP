import { HttpClient } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { SessionService } from '../../core/services/session.service';
import { ToastService } from '../../core/services/toast.service';
import { LoginComponent } from './login.component';

describe('LoginComponent - OAuth2 redirect', () => {
  const verifierKey = 'discord_login_verifier';
  const user = { activo: true, token: 'test-token', id: 1 };

  beforeEach(() => {
    sessionStorage.clear();
    window.history.replaceState(null, '', '/login/callback');
  });

  function setup(fragment: string, response = of(user)) {
    const navigate = vi.fn().mockResolvedValue(true);
    const post = vi.fn().mockReturnValue(response);
    const setEmpleado = vi.fn();
    const logout = vi.fn();
    const success = vi.fn();
    const error = vi.fn();
    const component = new LoginComponent(
      { navigate } as unknown as Router,
      { snapshot: { fragment, routeConfig: { path: 'login/callback' } } } as unknown as ActivatedRoute,
      { post } as unknown as HttpClient,
      { setEmpleado, logout } as unknown as SessionService,
      { success, error } as unknown as ToastService
    );
    return { component, navigate, post, setEmpleado, logout, success, error };
  }

  it('exchanges the code and stores the session before navigating', async () => {
    const { component, post, setEmpleado, navigate, success } = setup('code=temporary');
    sessionStorage.setItem(verifierKey, 'verifier');
    component.ngOnInit();
    await vi.waitFor(() => expect(navigate).toHaveBeenCalledWith(['/dashboard'], { replaceUrl: true }));
    expect(post).toHaveBeenCalledWith(expect.stringContaining('/login/discord/exchange'),
      { code: 'temporary', verifier: 'verifier' });
    expect(setEmpleado).toHaveBeenCalledWith(user);
    expect(success).toHaveBeenCalled();
    expect(sessionStorage.getItem(verifierKey)).toBeNull();
    expect(window.location.hash).toBe('');
  });

  it('handles inactive employees without exchanging a code', async () => {
    const { component, post, logout, error, navigate } = setup('error=inactive');
    sessionStorage.setItem(verifierKey, 'verifier');
    component.ngOnInit();
    await vi.waitFor(() => expect(navigate).toHaveBeenCalledWith(['/login'], { replaceUrl: true }));
    expect(post).not.toHaveBeenCalled();
    expect(logout).toHaveBeenCalled();
    expect(error).toHaveBeenCalledWith('Tu acceso está desactivado.');
  });

  it('rejects a callback opened without the original tab verifier', async () => {
    const { component, post, navigate } = setup('code=temporary');
    component.ngOnInit();
    await vi.waitFor(() => expect(navigate).toHaveBeenCalledWith(['/login'], { replaceUrl: true }));
    expect(post).not.toHaveBeenCalled();
  });

  it('allows retry after an exchange error', async () => {
    const { component, logout, setEmpleado, navigate } = setup('code=temporary',
      throwError(() => new Error('Rejected')));
    sessionStorage.setItem(verifierKey, 'verifier');
    component.ngOnInit();
    await vi.waitFor(() => expect(component.loading()).toBe(false));
    expect(logout).toHaveBeenCalled();
    expect(setEmpleado).not.toHaveBeenCalled();
    expect(navigate).toHaveBeenCalledWith(['/login'], { replaceUrl: true });
  });
});
