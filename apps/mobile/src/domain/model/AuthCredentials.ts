export interface AuthCredentialsPayload {
  email: string;
  password: string;
}

export class AuthCredentials {
  private constructor(
    public readonly email: string,
    public readonly password: string
  ) {}

  static create(email: string, password: string): AuthCredentials {
    const normalizedEmail = email?.trim() ?? '';
    if (!normalizedEmail || !normalizedEmail.includes('@')) {
      throw new Error('Correo electrónico inválido');
    }
    if (!password || password.trim().length === 0) {
      throw new Error('La contraseña es obligatoria');
    }
    return new AuthCredentials(normalizedEmail, password);
  }

  toPayload(): AuthCredentialsPayload {
    return {
      email: this.email,
      password: this.password
    };
  }
}
