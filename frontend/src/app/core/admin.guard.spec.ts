import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, GuardResult, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { firstValueFrom, isObservable, of } from 'rxjs';
import { beforeEach, describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';
import { adminGuard } from './admin.guard';
import { User } from './models';

describe('adminGuard', () => {
  let router: Router;
  let currentUser: User | null;

  beforeEach(() => {
    currentUser = null;
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { loadCurrentUser: () => of(currentUser) },
        },
      ],
    });
    router = TestBed.inject(Router);
  });

  async function activate(): Promise<GuardResult> {
    const result = TestBed.runInInjectionContext(() =>
      adminGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    );
    return isObservable(result) ? firstValueFrom(result) : await result;
  }

  it('allows administrators', async () => {
    currentUser = { userId: 1, nom: 'Admin', email: 'admin@lab.fr', role: 'ADMIN' };

    expect(await activate()).toBe(true);
  });

  it('redirects authenticated non-admins to the dashboard', async () => {
    currentUser = { userId: 2, nom: 'User', email: 'user@lab.fr', role: 'TECHNICIEN' };

    const result = await activate();

    expect(result instanceof UrlTree).toBe(true);
    expect(router.serializeUrl(result as UrlTree)).toBe('/dashboard');
  });

  it('redirects unauthenticated users to login', async () => {
    const result = await activate();

    expect(result instanceof UrlTree).toBe(true);
    expect(router.serializeUrl(result as UrlTree)).toBe('/login');
  });
});
