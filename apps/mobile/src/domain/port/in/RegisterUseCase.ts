import { UserSession } from '../../model/UserSession';

export interface RegisterCommand {
  fullName: string;
  email: string;
  password: string;
  role?: string | null;
}

export interface RegisterUseCase {
  register(command: RegisterCommand): Promise<UserSession>;
}
