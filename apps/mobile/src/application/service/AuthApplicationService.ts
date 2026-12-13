import { AuthCredentials } from '../../domain/model/AuthCredentials';
import { RegisterData } from '../../domain/model/RegisterData';
import { UserSession } from '../../domain/model/UserSession';
import { LoginCommand, LoginUseCase } from '../../domain/port/in/LoginUseCase';
import { LogoutUseCase } from '../../domain/port/in/LogoutUseCase';
import { RegisterCommand, RegisterUseCase } from '../../domain/port/in/RegisterUseCase';
import {
  AuthGatewayPort,
  CognitoPkceExchangeCommand
} from '../../domain/port/out/AuthGatewayPort';
import { SessionStoragePort } from '../../domain/port/out/SessionStoragePort';

/**
 * Servicio de aplicación de autenticación.
 * Orquesta validaciones de dominio, llamadas al gateway remoto (MS-01 / Cognito PKCE)
 * y persistencia local de sesión.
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

  async loginWithCognitoCode(
    command: CognitoPkceExchangeCommand
  ): Promise<UserSession> {
    const code = command?.code?.trim() ?? '';
    const codeVerifier = command?.codeVerifier?.trim() ?? '';
    if (!code) {
      throw new Error('El código de autorización PKCE es obligatorio');
    }
    if (!codeVerifier) {
      throw new Error('El code_verifier PKCE es obligatorio');
    }

    const response = await this.authGateway.exchangeCognitoCode({
      code,
      codeVerifier,
      redirectUri: command.redirectUri
    });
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
