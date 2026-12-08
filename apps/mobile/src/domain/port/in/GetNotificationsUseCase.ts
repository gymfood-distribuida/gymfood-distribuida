import { NotificationRecord } from '../../model/NotificationRecord';
import { UserSession } from '../../model/UserSession';

export interface GetNotificationsUseCase {
  getHistory(token?: string): Promise<NotificationRecord[]>;
  getWelcomeStatusForUser(email: string, token?: string): Promise<NotificationRecord | null>;
  sendTestWelcome(session: UserSession): Promise<NotificationRecord>;
}
