import { UserRole, parseUserRole } from './UserRole';

export interface AuthResponseDTO {
  token: string;
  email: string;
  fullName: string;
  role: string;
}

export class UserSession {
  private constructor(
    public readonly token: string,
    public readonly email: string,
    public readonly fullName: string,
    public readonly role: UserRole
  ) {}

  /**
   * Factory Method: centraliza la creación validada de la sesión a partir
   * de la respuesta JSON de MS-01 Auth.
   */
  static fromAuthResponse(response: AuthResponseDTO): UserSession {
    const token = response?.token?.trim() ?? '';
    if (!token) {
      throw new Error('El servidor no devolvió un token JWT válido');
    }
    const email = response?.email?.trim() ?? '';
    if (!email || !email.includes('@')) {
      throw new Error('La sesión recibida no contiene un correo válido');
    }
    const fullName = response?.fullName?.trim() ?? '';
    if (!fullName) {
      throw new Error('La sesión recibida no contiene el nombre del usuario');
    }
    const role = parseUserRole(response.role);
    return new UserSession(token, email, fullName, role);
  }

  static fromSnapshot(raw: unknown): UserSession | null {
    if (!raw || typeof raw !== 'object') {
      return null;
    }
    const candidate = raw as Partial<AuthResponseDTO>;
    if (!candidate.token || !candidate.email || !candidate.fullName) {
      return null;
    }
    try {
      return UserSession.fromAuthResponse({
        token: candidate.token,
        email: candidate.email,
        fullName: candidate.fullName,
        role: candidate.role ?? 'CLIENTE'
      });
    } catch {
      return null;
    }
  }

  toJSON(): AuthResponseDTO {
    return {
      token: this.token,
      email: this.email,
      fullName: this.fullName,
      role: this.role
    };
  }
}
