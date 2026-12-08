import { NotificationRecordDTO } from '../../model/NotificationRecord';

export interface WelcomeNotificationPayload {
  email: string;
  fullName: string;
  role: string;
  message?: string;
}

export interface NotificationGatewayPort {
  fetchHistory(token?: string): Promise<NotificationRecordDTO[]>;
  sendWelcome(
    payload: WelcomeNotificationPayload,
    token?: string
  ): Promise<NotificationRecordDTO>;
}
