import { UserSession } from '../../model/UserSession';

export interface SessionStoragePort {
  save(session: UserSession): Promise<void>;
  load(): Promise<UserSession | null>;
  clear(): Promise<void>;
}
