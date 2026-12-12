import { describe, expect, it, vi } from 'vitest';
import { AuthApplicationService } from '../application/service/AuthApplicationService';
import { NotificationApplicationService } from '../application/service/NotificationApplicationService';
import { UserSession } from '../domain/model/UserSession';
import { AuthGatewayPort } from '../domain/port/out/AuthGatewayPort';
import { NotificationGatewayPort } from '../domain/port/out/NotificationGatewayPort';
import { SessionStoragePort } from '../domain/port/out/SessionStoragePort';

function createMemoryStorage(): SessionStoragePort {
  let stored: UserSession | null = null;
  return {
    save: vi.fn(async (session: UserSession) => {
      stored = session;
    }),
    load: vi.fn(async () => stored),
    clear: vi.fn(async () => {
      stored = null;
    })
  };
}

describe('Application Services (Use Cases)', () => {
  it('AuthApplicationService.login valida, llama al gateway y persiste la sesión', async () => {
    const authGateway: AuthGatewayPort = {
      login: vi.fn(async () => ({
        token: 'jwt-login-1',
        email: 'ana@gymfood.com',
        fullName: 'Ana Pérez',
        role: 'ADMIN'
      })),
      register: vi.fn(),
      exchangeCognitoCode: vi.fn()
    };
    const storage = createMemoryStorage();
    const service = new AuthApplicationService(authGateway, storage);

    const session = await service.login({
      email: '  ana@gymfood.com ',
      password: 'password123'
    });

    expect(authGateway.login).toHaveBeenCalledTimes(1);
    expect(storage.save).toHaveBeenCalledWith(session);
    expect(session.role).toBe('ADMIN');
    expect(await service.restoreSession()).toEqual(session);
  });

  it('AuthApplicationService.loginWithCognitoCode intercambia PKCE y persiste sesión con rol autoritativo', async () => {
    const authGateway: AuthGatewayPort = {
      login: vi.fn(),
      register: vi.fn(),
      exchangeCognitoCode: vi.fn(async () => ({
        token: 'cognito-access-jwt',
        email: 'empleado@gymfood.com',
        fullName: 'Camila Torres',
        role: 'EMPLEADO'
      }))
    };
    const storage = createMemoryStorage();
    const service = new AuthApplicationService(authGateway, storage);

    const session = await service.loginWithCognitoCode({
      code: 'auth-code-123',
      codeVerifier: 'verifier-xyz',
      redirectUri: 'gymfood://callback'
    });

    expect(authGateway.exchangeCognitoCode).toHaveBeenCalledWith({
      code: 'auth-code-123',
      codeVerifier: 'verifier-xyz',
      redirectUri: 'gymfood://callback'
    });
    expect(storage.save).toHaveBeenCalledWith(session);
    expect(session.role).toBe('EMPLEADO');
  });

  it('AuthApplicationService.register crea cuenta, guarda sesión y logout la limpia', async () => {
    const authGateway: AuthGatewayPort = {
      login: vi.fn(),
      register: vi.fn(async () => ({
        token: 'jwt-reg-1',
        email: 'luis@gymfood.com',
        fullName: 'Luis Luna',
        role: 'JEFE'
      })),
      exchangeCognitoCode: vi.fn()
    };
    const storage = createMemoryStorage();
    const service = new AuthApplicationService(authGateway, storage);

    const session = await service.register({
      fullName: 'Luis Luna',
      email: 'luis@gymfood.com',
      password: 'password123',
      role: 'JEFE'
    });

    expect(session.token).toBe('jwt-reg-1');
    expect(await service.restoreSession()).not.toBeNull();

    await service.logout();
    expect(storage.clear).toHaveBeenCalledTimes(1);
    expect(await service.restoreSession()).toBeNull();
  });

  it('NotificationApplicationService consulta historial, estado de bienvenida y dispara prueba', async () => {
    const gateway: NotificationGatewayPort = {
      fetchHistory: vi.fn(async () => [
        {
          event: 'USER_REGISTERED',
          email: 'luis@gymfood.com',
          fullName: 'Luis Luna',
          role: 'CLIENTE',
          message: 'Bienvenido Luis',
          timestamp: '2026-12-08T16:10:00Z',
          status: 'ENVIADO_A_N8N'
        }
      ]),
      sendWelcome: vi.fn(async (payload) => ({
        event: 'USER_REGISTERED',
        email: payload.email,
        fullName: payload.fullName,
        role: payload.role,
        message: 'Alerta enviada',
        timestamp: '2026-12-08T16:15:00Z',
        status: 'ENVIADO_A_N8N'
      }))
    };

    const service = new NotificationApplicationService(gateway);
    const welcome = await service.getWelcomeStatusForUser(
      'LUIS@gymfood.com',
      'jwt-token'
    );
    expect(welcome?.isDeliveredToN8n()).toBe(true);

    const session = UserSession.fromAuthResponse({
      token: 'jwt-token',
      email: 'luis@gymfood.com',
      fullName: 'Luis Luna',
      role: 'CLIENTE'
    });
    const sent = await service.sendTestWelcome(session);
    expect(sent.status).toBe('ENVIADO_A_N8N');
    expect(gateway.sendWelcome).toHaveBeenCalledWith(
      {
        email: 'luis@gymfood.com',
        fullName: 'Luis Luna',
        role: 'CLIENTE'
      },
      'jwt-token'
    );
  });
});
