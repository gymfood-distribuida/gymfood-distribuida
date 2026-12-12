import { describe, expect, it } from 'vitest';
import { AuthCredentials } from '../domain/model/AuthCredentials';
import { NotificationRecord } from '../domain/model/NotificationRecord';
import { RegisterData } from '../domain/model/RegisterData';
import { parseUserRole } from '../domain/model/UserRole';
import { UserSession } from '../domain/model/UserSession';

describe('Domain Models', () => {
  describe('UserRole', () => {
    it('normaliza roles válidos incluyendo EMPLEADO y usa CLIENTE por defecto si está vacío', () => {
      expect(parseUserRole(undefined)).toBe('CLIENTE');
      expect(parseUserRole('   ')).toBe('CLIENTE');
      expect(parseUserRole('empleado')).toBe('EMPLEADO');
      expect(parseUserRole('jefe')).toBe('JEFE');
      expect(parseUserRole('admin')).toBe('ADMIN');
    });

    it('rechaza roles no soportados', () => {
      expect(() => parseUserRole('INVITADO')).toThrow('Rol no soportado');
    });
  });

  describe('AuthCredentials', () => {
    it('crea credenciales válidas normalizando espacios en email', () => {
      const creds = AuthCredentials.create('  ana@gymfood.com  ', 'secreto123');
      expect(creds.toPayload()).toEqual({
        email: 'ana@gymfood.com',
        password: 'secreto123'
      });
    });

    it('rechaza correo inválido o contraseña vacía', () => {
      expect(() => AuthCredentials.create('invalido', 'secreto123')).toThrow(
        'Correo electrónico inválido'
      );
      expect(() => AuthCredentials.create('ana@gymfood.com', '   ')).toThrow(
        'La contraseña es obligatoria'
      );
    });
  });

  describe('RegisterData', () => {
    it('valida y construye RegisterData alineado con MS-01 Auth', () => {
      const data = RegisterData.create(
        '  Esteban Paredes ',
        'esteban@gymfood.com',
        'secreto123',
        'admin'
      );
      expect(data.toPayload()).toEqual({
        fullName: 'Esteban Paredes',
        email: 'esteban@gymfood.com',
        password: 'secreto123',
        role: 'ADMIN'
      });
    });

    it('rechaza nombre vacío o contraseña menor a 6 caracteres', () => {
      expect(() =>
        RegisterData.create('', 'a@gymfood.com', 'secreto123', 'CLIENTE')
      ).toThrow('El nombre completo es obligatorio');
      expect(() =>
        RegisterData.create('Ana', 'a@gymfood.com', '123', 'CLIENTE')
      ).toThrow('al menos 6 caracteres');
    });
  });

  describe('UserSession Factory Method', () => {
    it('construye UserSession desde la respuesta JSON de MS-01', () => {
      const session = UserSession.fromAuthResponse({
        token: 'jwt-abc-123',
        email: 'ana@gymfood.com',
        fullName: 'Ana Pérez',
        role: 'EMPLEADO'
      });

      expect(session.token).toBe('jwt-abc-123');
      expect(session.email).toBe('ana@gymfood.com');
      expect(session.fullName).toBe('Ana Pérez');
      expect(session.role).toBe('EMPLEADO');
    });

    it('falla si falta el token JWT', () => {
      expect(() =>
        UserSession.fromAuthResponse({
          token: '  ',
          email: 'ana@gymfood.com',
          fullName: 'Ana Pérez',
          role: 'CLIENTE'
        })
      ).toThrow('token JWT');
    });

    it('rehidrata snapshot válido y retorna null si es inválido', () => {
      const session = UserSession.fromSnapshot({
        token: 'jwt-123',
        email: 'cli@gymfood.com',
        fullName: 'Carlos',
        role: 'CLIENTE'
      });
      expect(session?.role).toBe('CLIENTE');
      expect(UserSession.fromSnapshot({ token: '' })).toBeNull();
    });
  });

  describe('NotificationRecord', () => {
    it('identifica evento de bienvenida y entrega a n8n', () => {
      const record = NotificationRecord.fromPayload({
        event: 'USER_REGISTERED',
        email: 'esteban@gymfood.com',
        fullName: 'Esteban',
        role: 'CLIENTE',
        message: 'Bienvenido Esteban a GymFood',
        timestamp: '2026-12-08T16:00:00Z',
        status: 'ENVIADO_A_N8N'
      });

      expect(record.isWelcomeEvent()).toBe(true);
      expect(record.isDeliveredToN8n()).toBe(true);
    });
  });
});
