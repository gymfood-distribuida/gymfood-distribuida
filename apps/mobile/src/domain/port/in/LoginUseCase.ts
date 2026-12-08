import { UserSession } from '../../model/UserSession';

export interface LoginCommand {
  email: string;
  password: string;
}

export interface LoginUseCase {
  login(command: LoginCommand): Promise<UserSession>;
}
