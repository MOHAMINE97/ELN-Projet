import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { AuthCredentials, AuthResponse, RegisterRequest, User } from './models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly storageKey = 'eln_access_token';

  readonly user = signal<User | null>(null);

  get token(): string | null {
    return localStorage.getItem(this.storageKey);
  }

  login(credentials: AuthCredentials): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login', credentials).pipe(
      tap((response) => this.startSession(response)),
    );
  }

  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/register', request).pipe(
      tap((response) => this.startSession(response)),
    );
  }

  loadCurrentUser(): Observable<User | null> {
    if (this.user()) {
      return of(this.user());
    }

    if (!this.token) {
      return of(null);
    }

    return this.http.get<User>('/api/auth/me').pipe(
      tap((user) => this.user.set(user)),
      map((user) => user),
      catchError(() => {
        this.logout();
        return of(null);
      }),
    );
  }

  logout(): void {
    localStorage.removeItem(this.storageKey);
    this.user.set(null);
  }

  private startSession(response: AuthResponse): void {
    localStorage.setItem(this.storageKey, response.token);
    this.user.set({
      userId: response.userId,
      email: response.email,
      nom: response.nom,
      role: response.role,
    });
  }
}
