import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { AuthResponse, LoginRequest, RegisterRequest } from '../models/gymfood.models';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private readonly API_URL = environment.authApiUrl;

  currentUser = signal<AuthResponse | null>(this.loadStoredUser());

  register(payload: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API_URL}/register`, payload).pipe(
      tap((res) => this.saveSession(res))
    );
  }

  login(payload: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API_URL}/login`, payload).pipe(
      tap((res) => this.saveSession(res))
    );
  }

  logout(): void {
    localStorage.removeItem('gymfood_session');
    this.currentUser.set(null);
  }

  isAuthenticated(): boolean {
    return this.currentUser() !== null;
  }

  private saveSession(user: AuthResponse): void {
    localStorage.setItem('gymfood_session', JSON.stringify(user));
    this.currentUser.set(user);
  }

  private loadStoredUser(): AuthResponse | null {
    const raw = localStorage.getItem('gymfood_session');
    return raw ? (JSON.parse(raw) as AuthResponse) : null;
  }
}