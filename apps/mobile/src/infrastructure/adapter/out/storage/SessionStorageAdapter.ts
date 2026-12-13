import AsyncStorage from '@react-native-async-storage/async-storage';
import { UserSession } from '../../../../domain/model/UserSession';
import { SessionStoragePort } from '../../../../domain/port/out/SessionStoragePort';

export interface KeyValueStorageDriver {
  getItem(key: string): Promise<string | null>;
  setItem(key: string, value: string): Promise<void>;
  removeItem(key: string): Promise<void>;
}

const SESSION_STORAGE_KEY = 'gymfood_session';

export class SessionStorageAdapter implements SessionStoragePort {
  constructor(
    private readonly driver: KeyValueStorageDriver = AsyncStorage,
    private readonly storageKey: string = SESSION_STORAGE_KEY
  ) {}

  async save(session: UserSession): Promise<void> {
    await this.driver.setItem(this.storageKey, JSON.stringify(session.toJSON()));
  }

  async load(): Promise<UserSession | null> {
    const raw = await this.driver.getItem(this.storageKey);
    if (!raw) {
      return null;
    }
    try {
      const parsed: unknown = JSON.parse(raw);
      return UserSession.fromSnapshot(parsed);
    } catch {
      return null;
    }
  }

  async clear(): Promise<void> {
    await this.driver.removeItem(this.storageKey);
  }
}
