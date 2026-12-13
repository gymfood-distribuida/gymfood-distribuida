import { UserSession } from '../../model/UserSession';
import { CognitoPkceExchangeCommand } from '../out/AuthGatewayPort';

export interface LoginCommand {
  email: string;
  password: string;
}

export interface LoginUseCase {
  login(command: LoginCommand): Promise<UserSession>;
  loginWithCognitoCode(command: CognitoPkceExchangeCommand): Promise<UserSession>;
}
