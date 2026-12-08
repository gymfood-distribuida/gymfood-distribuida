import { UserRole, parseUserRole } from './UserRole';

export interface RegisterDataPayload {
  fullName: string;
  email: string;
  password: string;
  role: UserRole;
}

export class RegisterData {
  private constructor(
    public readonly fullName: string,
    public readonly email: string,
    public readonly password: string,
    public readonly role: UserRole
  ) {}

  static create(
    fullName: string,
    email: string,
    password: string,
    role?: string | null
  ): RegisterData {
    const normalizedName = fullName?.trim() ?? '';
    if (normalizedName.length === 0) {
      throw new Error('El nombre completo es obligatorio');
    }
    const normalizedEmail = email?.trim() ?? '';
    if (!normalizedEmail || !normalizedEmail.includes('@')) {
      throw new Error('Correo electrónico inválido');
    }
    if (!password || password.trim().length < 6) {
      throw new Error('La contraseña debe tener al menos 6 caracteres');
    }
    return new RegisterData(
      normalizedName,
      normalizedEmail,
      password,
      parseUserRole(role)
    );
  }

  toPayload(): RegisterDataPayload {
    return {
      fullName: this.fullName,
      email: this.email,
      password: this.password,
      role: this.role
    };
  }
}
