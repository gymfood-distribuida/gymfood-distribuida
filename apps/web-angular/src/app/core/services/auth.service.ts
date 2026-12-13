import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, catchError, from, map, of, switchMap, tap, throwError } from 'rxjs';
import {
  AcceptInvitationRequest,
  AcceptInvitationResponse,
  AuthMeResponse,
  AuthResponse,
  LoginRequest,
  RegisterRequest
} from '../models/gymfood.models';
import { environment } from '../../../environments/environment';

interface CognitoTokenResponse {
  access_token: string;
  id_token?: string;
  refresh_token?: string;
  token_type?: string;
  expires_in?: number;
}

const SESSION_STORAGE_KEY = 'gymfood_session';
const PKCE_VERIFIER_KEY = 'gymfood_pkce_verifier';
const PKCE_STATE_KEY = 'gymfood_pkce_state';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private readonly API_URL = environment.authApiUrl;

  readonly useCognito = environment.useCognito;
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

  acceptInvitation(payload: AcceptInvitationRequest): Observable<AcceptInvitationResponse> {
    return this.http.post<AcceptInvitationResponse>(`${this.API_URL}/invitations/accept`, payload);
  }

  fetchMe(bearerToken?: string): Observable<AuthMeResponse> {
    const headers = bearerToken
      ? new HttpHeaders({ Authorization: `Bearer ${bearerToken}` })
      : undefined;
    return this.http.get<AuthMeResponse>(`${this.API_URL}/me`, { headers });
  }

  syncProfile(fullName?: string, bearerToken?: string): Observable<unknown> {
    const headers = bearerToken
      ? new HttpHeaders({ Authorization: `Bearer ${bearerToken}` })
      : undefined;
    return this.http.post(`${this.API_URL}/sync-profile`, { fullName }, { headers });
  }

  startCognitoLogin(mode: 'login' | 'signup' = 'login'): void {
    void this.buildCognitoAuthorizeUrl(mode).then((url) => {
      window.location.assign(url);
    });
  }

  async buildCognitoAuthorizeUrl(mode: 'login' | 'signup' = 'login'): Promise<string> {
    const codeVerifier = this.generateRandomBase64Url(64);
    const codeChallenge = await this.sha256Base64Url(codeVerifier);
    const state = this.generateRandomBase64Url(32);

    sessionStorage.setItem(PKCE_VERIFIER_KEY, codeVerifier);
    sessionStorage.setItem(PKCE_STATE_KEY, state);

    const endpoint = mode === 'signup' ? '/signup' : '/oauth2/authorize';
    const params = new URLSearchParams({
      response_type: 'code',
      client_id: environment.cognito.webClientId,
      redirect_uri: environment.cognito.redirectUri,
      scope: 'openid email profile',
      code_challenge_method: 'S256',
      code_challenge: codeChallenge,
      state
    });

    return `${environment.cognito.hostedUiDomain}${endpoint}?${params.toString()}`;
  }

  handleCognitoCallback(code: string, returnedState: string | null): Observable<AuthResponse> {
    const expectedState = sessionStorage.getItem(PKCE_STATE_KEY);
    const codeVerifier = sessionStorage.getItem(PKCE_VERIFIER_KEY);
    sessionStorage.removeItem(PKCE_STATE_KEY);
    sessionStorage.removeItem(PKCE_VERIFIER_KEY);

    if (!code || !codeVerifier) {
      return throwError(() => new Error('No se encontró el code_verifier PKCE activo.'));
    }
    if (expectedState && returnedState !== expectedState) {
      return throwError(() => new Error('Parámetro state PKCE inválido.'));
    }

    const body = new URLSearchParams({
      grant_type: 'authorization_code',
      client_id: environment.cognito.webClientId,
      code,
      redirect_uri: environment.cognito.redirectUri,
      code_verifier: codeVerifier
    });

    return this.http
      .post<CognitoTokenResponse>(
        `${environment.cognito.hostedUiDomain}/oauth2/token`,
        body.toString(),
        {
          headers: new HttpHeaders({
            'Content-Type': 'application/x-www-form-urlencoded'
          })
        }
      )
      .pipe(
        switchMap((tokenRes) => {
          const accessToken = tokenRes.access_token;
          if (!accessToken) {
            return throwError(() => new Error('Cognito no devolvió access_token.'));
          }
          const idClaims = this.decodeJwtPayload(tokenRes.id_token);
          const accessClaims = this.decodeJwtPayload(accessToken);
          const derivedName =
            (typeof idClaims['name'] === 'string' && idClaims['name']) ||
            (typeof idClaims['email'] === 'string' && idClaims['email'].split('@')[0]) ||
            (typeof accessClaims['username'] === 'string' && accessClaims['username']) ||
            'Usuario GymFood';

          return this.fetchMe(accessToken).pipe(
            switchMap((me) => {
              if (me.synced) {
                return of({ me, accessToken, tokenRes, derivedName });
              }
              return this.syncProfile(derivedName, accessToken).pipe(
                catchError((err) => {
                  // Cognito access_token no siempre incluye email/email_verified; fallback controlado con id_token si está disponible.
                  if (tokenRes.id_token && err?.status === 403) {
                    return this.syncProfile(derivedName, tokenRes.id_token);
                  }
                  return throwError(() => err);
                }),
                switchMap(() =>
                  this.fetchMe(accessToken).pipe(
                    map((syncedMe) => ({ me: syncedMe, accessToken, tokenRes, derivedName }))
                  )
                )
              );
            }),
            map(({ me, accessToken: token, tokenRes: tokens, derivedName: fallbackName }) => {
              const resolvedEmail =
                me.email ||
                (typeof idClaims['email'] === 'string' ? idClaims['email'] : '') ||
                '';
              const session: AuthResponse = {
                token,
                email: resolvedEmail,
                fullName:
                  (typeof idClaims['name'] === 'string' && idClaims['name']) ||
                  (resolvedEmail ? resolvedEmail.split('@')[0] : fallbackName),
                role: me.role,
                sub: me.sub,
                tokenVersion: me.tokenVersion,
                synced: me.synced,
                idToken: tokens.id_token,
                refreshToken: tokens.refresh_token
              };
              this.saveSession(session);
              return session;
            })
          );
        })
      );
  }

  logout(redirectCognito = false): void {
    localStorage.removeItem(SESSION_STORAGE_KEY);
    sessionStorage.removeItem(PKCE_VERIFIER_KEY);
    sessionStorage.removeItem(PKCE_STATE_KEY);
    this.currentUser.set(null);

    if (redirectCognito && this.useCognito && typeof window !== 'undefined') {
      const params = new URLSearchParams({
        client_id: environment.cognito.webClientId,
        logout_uri: environment.cognito.logoutUri
      });
      window.location.assign(`${environment.cognito.hostedUiDomain}/logout?${params.toString()}`);
    }
  }

  getAccessToken(): string | null {
    return this.currentUser()?.token ?? null;
  }

  isAuthenticated(): boolean {
    return this.currentUser() !== null;
  }

  hasAnyRole(allowedRoles: readonly string[]): boolean {
    const role = this.currentUser()?.role?.toUpperCase();
    return Boolean(role && allowedRoles.includes(role));
  }

  private saveSession(user: AuthResponse): void {
    localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(user));
    this.currentUser.set(user);
  }

  private loadStoredUser(): AuthResponse | null {
    try {
      const raw = localStorage.getItem(SESSION_STORAGE_KEY);
      return raw ? (JSON.parse(raw) as AuthResponse) : null;
    } catch {
      return null;
    }
  }

  private generateRandomBase64Url(byteLength: number): string {
    const bytes = new Uint8Array(byteLength);
    window.crypto.getRandomValues(bytes);
    return this.toBase64Url(bytes);
  }

  private async sha256Base64Url(input: string): Promise<string> {
    const encoded = new TextEncoder().encode(input);
    const digest = await window.crypto.subtle.digest('SHA-256', encoded);
    return this.toBase64Url(new Uint8Array(digest));
  }

  private toBase64Url(bytes: Uint8Array): string {
    let binary = '';
    for (const byte of bytes) {
      binary += String.fromCharCode(byte);
    }
    return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/g, '');
  }

  private decodeJwtPayload(token?: string): Record<string, unknown> {
    if (!token || !token.includes('.')) {
      return {};
    }
    try {
      const payloadSegment = token.split('.')[1];
      const base64 = payloadSegment.replace(/-/g, '+').replace(/_/g, '/');
      const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
      return JSON.parse(atob(padded)) as Record<string, unknown>;
    } catch {
      return {};
    }
  }
}
