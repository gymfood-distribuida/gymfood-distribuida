import { AuthCredentials } from '../../model/AuthCredentials';
import { RegisterData } from '../../model/RegisterData';
import { AuthResponseDTO } from '../../model/UserSession';

export interface CognitoPkceExchangeCommand {
  code: string;
  codeVerifier: string;
  redirectUri?: string;
}

export interface AuthGatewayPort {
  login(credentials: AuthCredentials): Promise<AuthResponseDTO>;
  register(data: RegisterData): Promise<AuthResponseDTO>;
  exchangeCognitoCode(command: CognitoPkceExchangeCommand): Promise<AuthResponseDTO>;
}
