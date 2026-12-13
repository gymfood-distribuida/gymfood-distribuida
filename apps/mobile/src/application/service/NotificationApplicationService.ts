import { NotificationRecord } from '../../domain/model/NotificationRecord';
import { UserSession } from '../../domain/model/UserSession';
import { GetNotificationsUseCase } from '../../domain/port/in/GetNotificationsUseCase';
import { NotificationGatewayPort } from '../../domain/port/out/NotificationGatewayPort';

/**
 * Servicio de aplicación para consultar historial y disparar alertas de bienvenida en MS-08.
 */
export class NotificationApplicationService implements GetNotificationsUseCase {
  constructor(private readonly notificationGateway: NotificationGatewayPort) {}

  async getHistory(token?: string): Promise<NotificationRecord[]> {
    const records = await this.notificationGateway.fetchHistory(token);
    return records.map((record) => NotificationRecord.fromPayload(record));
  }

  async getWelcomeStatusForUser(
    email: string,
    token?: string
  ): Promise<NotificationRecord | null> {
    const normalizedEmail = email.trim().toLowerCase();
    if (!normalizedEmail) {
      return null;
    }
    const history = await this.getHistory(token);
    return (
      history.find(
        (record) =>
          record.email.trim().toLowerCase() === normalizedEmail &&
          record.isWelcomeEvent()
      ) ?? null
    );
  }

  async sendTestWelcome(session: UserSession): Promise<NotificationRecord> {
    const created = await this.notificationGateway.sendWelcome(
      {
        email: session.email,
        fullName: session.fullName,
        role: session.role
      },
      session.token
    );
    return NotificationRecord.fromPayload(created);
  }
}
