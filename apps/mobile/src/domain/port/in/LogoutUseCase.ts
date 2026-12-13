import { UserSession } from '../../model/UserSession';

export interface LogoutUseCase {
  logout(): Promise<void>;
  restoreSession(): Promise<UserSession | null>;
}
