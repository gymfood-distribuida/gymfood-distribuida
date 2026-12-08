import { AuthCredentials } from '../../model/AuthCredentials';
import { RegisterData } from '../../model/RegisterData';
import { AuthResponseDTO } from '../../model/UserSession';

export interface AuthGatewayPort {
  login(credentials: AuthCredentials): Promise<AuthResponseDTO>;
  register(data: RegisterData): Promise<AuthResponseDTO>;
}
