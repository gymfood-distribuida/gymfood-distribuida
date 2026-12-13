import { describe, expect, it, vi } from 'vitest';

vi.mock('@react-native-async-storage/async-storage', () => ({
  default: {
    getItem: vi.fn(async () => null),
    setItem: vi.fn(async () => undefined),
    removeItem: vi.fn(async () => undefined)
  }
}));

import { AuthCredentials } from '../domain/model/AuthCredentials';
import { RegisterData } from '../domain/model/RegisterData';
import { UserSession } from '../domain/model/UserSession';
import { ApiEndpointContext } from '../infrastructure/adapter/out/config/ApiEndpointStrategy';
import { AuthHttpAdapter } from '../infrastructure/adapter/out/http/AuthHttpAdapter';
import { NotificationHttpAdapter } from '../infrastructure/adapter/out/http/NotificationHttpAdapter';
import { createCognitoPkceRequest } from '../infrastructure/adapter/out/http/PkceCrypto';
import { createTraceparent } from '../infrastructure/adapter/out/http/TraceContext';
import {
  KeyValueStorageDriver,
  SessionStorageAdapter
} from '../infrastructure/adapter/out/storage/SessionStorageAdapter';

describe('Infrastructure Adapters', () => {
  describe('ApiEndpointStrategy', () => {
    it('alterna limpiamente entre entorno Local y Nube AWS (ALB) con configuración Cognito PKCE', () => {
      const context = new ApiEndpointContext('local', {
        EXPO_PUBLIC_AUTH_URL: 'https://alb-prod.gymfood.aws',
        EXPO_PUBLIC_NOTIFICATIONS_URL: 'https://alb-prod.gymfood.aws/api/notifications'
      });

      const expectedCognito = {
        region: 'us-east-1',
        userPoolId: 'us-east-1_tpDmSufWT',
        clientId: 'ivtlnhmabajs4dn8ace1t4grs',
        hostedUiDomain:
          'https://gymfood-qa-171078600470.auth.us-east-1.amazoncognito.com',
        redirectUri: 'gymfood://callback'
      };

      expect(context.getEndpoints()).toEqual({
        environment: 'local',
        label: 'Local (Docker / localhost)',
        authBaseUrl: 'http://localhost:8081/api/auth',
        notificationsBaseUrl: 'http://localhost:8088/api/notifications',
        isConfigured: true,
        cognito: expectedCognito
      });

      context.setEnvironment('cloud');
      expect(context.getEndpoints()).toEqual({
        environment: 'cloud',
        label: 'Nube AWS (ALB)',
        authBaseUrl: 'https://alb-prod.gymfood.aws/api/auth',
        notificationsBaseUrl: 'https://alb-prod.gymfood.aws/api/notifications',
        isConfigured: true,
        cognito: expectedCognito
      });
    });
  });

  describe('TraceContext, PKCE & HTTP Adapters', () => {
    it('genera cabeceras W3C traceparent válidas', () => {
      const traceparent = createTraceparent();
      expect(traceparent).toMatch(/^00-[0-9a-f]{32}-[0-9a-f]{16}-01$/);
    });

    it('genera solicitud PKCE S256 válida para AWS Cognito', async () => {
      const context = new ApiEndpointContext('cloud');
      const { cognito } = context.getEndpoints();
      const pkce = await createCognitoPkceRequest(cognito);

      expect(pkce.codeVerifier.length).toBeGreaterThanOrEqual(43);
      expect(pkce.codeChallenge.length).toBeGreaterThanOrEqual(43);
      expect(pkce.authorizeUrl).toContain(
        'https://gymfood-qa-171078600470.auth.us-east-1.amazoncognito.com/oauth2/authorize'
      );
      expect(pkce.authorizeUrl).toContain('client_id=ivtlnhmabajs4dn8ace1t4grs');
      expect(pkce.authorizeUrl).toContain('code_challenge_method=S256');
      expect(pkce.authorizeUrl).toContain(
        `redirect_uri=${encodeURIComponent('gymfood://callback')}`
      );
    });

    it('AuthHttpAdapter envía payload JSON y traceparent hacia MS-01 Auth', async () => {
      const endpoints = new ApiEndpointContext('local');
      const fetchMock = vi.fn(async () =>
        new Response(
          JSON.stringify({
            token: 'jwt-ms01',
            email: 'ana@gymfood.com',
            fullName: 'Ana Pérez',
            role: 'CLIENTE'
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

      const adapter = new AuthHttpAdapter(
        endpoints,
        fetchMock,
        () => '00-11111111111111111111111111111111-2222222222222222-01'
      );

      const loginResult = await adapter.login(
        AuthCredentials.create('ana@gymfood.com', 'secreto123')
      );
      expect(loginResult.token).toBe('jwt-ms01');
      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:8081/api/auth/login',
        expect.objectContaining({
          method: 'POST',
          headers: expect.objectContaining({
            traceparent:
              '00-11111111111111111111111111111111-2222222222222222-01'
          })
        })
      );

      await adapter.register(
        RegisterData.create('Ana Pérez', 'ana@gymfood.com', 'secreto123', 'JEFE')
      );
      expect(fetchMock).toHaveBeenLastCalledWith(
        'http://localhost:8081/api/auth/register',
        expect.objectContaining({
          method: 'POST',
          body: JSON.stringify({
            fullName: 'Ana Pérez',
            email: 'ana@gymfood.com',
            password: 'secreto123',
            role: 'JEFE'
          })
        })
      );
    });

    it('AuthHttpAdapter.exchangeCognitoCode intercambia PKCE, sincroniza perfil y resuelve rol desde /api/auth/me', async () => {
      const endpoints = new ApiEndpointContext('cloud', {
        EXPO_PUBLIC_AUTH_URL: 'https://alb.gymfood.aws',
        EXPO_PUBLIC_NOTIFICATIONS_URL: 'https://alb.gymfood.aws/api/notifications'
      });

      let meCallCount = 0;
      const fakeIdTokenPayload = btoa(
        JSON.stringify({ email: 'atleta@gymfood.com', name: 'Carlos Vega' })
      )
        .replace(/\+/g, '-')
        .replace(/\//g, '_')
        .replace(/=+$/g, '');
      const fakeIdToken = `hdr.${fakeIdTokenPayload}.sig`;

      const fetchMock = vi.fn(async (url: string) => {
        if (url.endsWith('/oauth2/token')) {
          return new Response(
            JSON.stringify({
              access_token: 'cognito-access-jwt',
              id_token: fakeIdToken
            }),
            { status: 200 }
          );
        }
        if (url.endsWith('/api/auth/me')) {
          meCallCount += 1;
          if (meCallCount === 1) {
            return new Response(
              JSON.stringify({
                sub: 'sub-123',
                email: 'atleta@gymfood.com',
                role: 'UNSYNCED_CLIENT',
                tokenVersion: 0,
                synced: false
              }),
              { status: 200 }
            );
          }
          return new Response(
            JSON.stringify({
              sub: 'sub-123',
              email: 'atleta@gymfood.com',
              role: 'CLIENTE',
              tokenVersion: 1,
              synced: true
            }),
            { status: 200 }
          );
        }
        if (url.endsWith('/api/auth/sync-profile')) {
          return new Response(
            JSON.stringify({
              id: 10,
              email: 'atleta@gymfood.com',
              fullName: 'Carlos Vega',
              role: 'CLIENTE',
              status: 'ACTIVE'
            }),
            { status: 200 }
          );
        }
        return new Response('Not Found', { status: 404 });
      });

      const adapter = new AuthHttpAdapter(endpoints, fetchMock);
      const sessionDto = await adapter.exchangeCognitoCode({
        code: 'code-abc',
        codeVerifier: 'verifier-abc'
      });

      expect(sessionDto).toEqual({
        token: 'cognito-access-jwt',
        email: 'atleta@gymfood.com',
        fullName: 'Carlos Vega',
        role: 'CLIENTE'
      });
      expect(meCallCount).toBe(2);
    });

    it('AuthHttpAdapter propaga mensaje de error devuelto por MS-01', async () => {
      const endpoints = new ApiEndpointContext('local');
      const fetchMock = vi.fn(async () =>
        new Response(JSON.stringify({ message: 'Credenciales inválidas' }), {
          status: 401
        })
      );
      const adapter = new AuthHttpAdapter(endpoints, fetchMock);

      await expect(
        adapter.login(AuthCredentials.create('ana@gymfood.com', 'wrong'))
      ).rejects.toThrow('Credenciales inválidas');
    });

    it('NotificationHttpAdapter consulta historial y envía bienvenida con traceparent y Bearer token', async () => {
      const endpoints = new ApiEndpointContext('local');
      const fetchMock = vi.fn(async (url: string) => {
        if (url.endsWith('/welcome')) {
          return new Response(
            JSON.stringify({
              event: 'USER_REGISTERED',
              email: 'ana@gymfood.com',
              fullName: 'Ana',
              role: 'CLIENTE',
              message: 'Hola Ana',
              timestamp: '2026-12-08T16:20:00Z',
              status: 'ENVIADO_A_N8N'
            }),
            { status: 200 }
          );
        }
        return new Response(JSON.stringify([]), { status: 200 });
      });

      const adapter = new NotificationHttpAdapter(
        endpoints,
        fetchMock,
        () => '00-aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa-bbbbbbbbbbbbbbbb-01'
      );

      await adapter.fetchHistory('jwt-xyz');
      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:8088/api/notifications',
        expect.objectContaining({
          method: 'GET',
          headers: expect.objectContaining({
            Authorization: 'Bearer jwt-xyz',
            traceparent:
              '00-aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa-bbbbbbbbbbbbbbbb-01'
          })
        })
      );

      const sent = await adapter.sendWelcome(
        { email: 'ana@gymfood.com', fullName: 'Ana', role: 'CLIENTE' },
        'jwt-xyz'
      );
      expect(sent.status).toBe('ENVIADO_A_N8N');
    });
  });

  describe('SessionStorageAdapter', () => {
    it('persiste, recupera y elimina la sesión JWT', async () => {
      const map = new Map<string, string>();
      const driver: KeyValueStorageDriver = {
        getItem: async (k) => map.get(k) ?? null,
        setItem: async (k, v) => {
          map.set(k, v);
        },
        removeItem: async (k) => {
          map.delete(k);
        }
      };

      const storage = new SessionStorageAdapter(driver);
      const session = UserSession.fromAuthResponse({
        token: 'jwt-store-1',
        email: 'store@gymfood.com',
        fullName: 'Store User',
        role: 'CLIENTE'
      });

      await storage.save(session);
      const loaded = await storage.load();
      expect(loaded?.token).toBe('jwt-store-1');
      expect(loaded?.role).toBe('CLIENTE');

      await storage.clear();
      expect(await storage.load()).toBeNull();
    });
  });
});
