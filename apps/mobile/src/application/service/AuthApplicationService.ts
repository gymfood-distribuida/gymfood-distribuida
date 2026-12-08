import { AuthCredentials } from '../../domain/model/AuthCredentials';
import { RegisterData } from '../../domain/model/RegisterData';
import { UserSession } from '../../domain/model/UserSession';
import { LoginCommand, LoginUseCase } from '../../domain/port/in/LoginUseCase';
import { LogoutUseCase } from '../../domain/port/in/LogoutUseCase';
import { RegisterCommand, RegisterUseCase } from '../../domain/port/in/RegisterUseCase';
import { AuthGatewayPort } from '../../domain/port/out/AuthGatewayPort';
import { SessionStoragePort } from '../../domain/port/out/SessionStoragePort';

/**
 * Servicio de aplicación de autenticación.
 * Orquesta validaciones de dominio, llamadas al gateway remoto y persistencia local de sesión.
 */
export class AuthApplicationService
  implements LoginUseCase, RegisterUseCase, LogoutUseCase
{
  constructor(
    private readonly authGateway: AuthGatewayPort,
    private readonly sessionStorage: SessionStoragePort
  ) {}

  async login(command: LoginCommand): Promise<UserSession> {
    const credentials = AuthCredentials.create(command.email, command.password);
    const response = await this.authGateway.login(credentials);
    const session = UserSession.fromAuthResponse(response);
    await this.sessionStorage.save(session);
    return session;
  }

  async register(command: RegisterCommand): Promise<UserSession> {
    const data = RegisterData.create(
      command.fullName,
      command.email,
      command.password,
      command.role
    );
    const response = await this.authGateway.register(data);
    const session = UserSession.fromAuthResponse(response);
    await this.sessionStorage.save(session);
    return session;
  }

  async logout(): Promise<void> {
    await this.sessionStorage.clear();
  }

  async restoreSession(): Promise<UserSession | null> {
    return this.sessionStorage.load();
  }
}
