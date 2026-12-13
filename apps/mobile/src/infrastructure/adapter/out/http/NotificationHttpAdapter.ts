import { NotificationRecordDTO } from '../../../../domain/model/NotificationRecord';
import {
  NotificationGatewayPort,
  WelcomeNotificationPayload
} from '../../../../domain/port/out/NotificationGatewayPort';
import { ApiEndpointProvider } from '../config/ApiEndpointStrategy';
import { FetchLike } from './AuthHttpAdapter';
import { createTraceparent } from './TraceContext';

export class NotificationHttpAdapter implements NotificationGatewayPort {
  constructor(
    private readonly endpointProvider: ApiEndpointProvider,
    private readonly httpClient: FetchLike = (input, init) => fetch(input, init),
    private readonly traceparentFactory: () => string = createTraceparent
  ) {}

  async fetchHistory(token?: string): Promise<NotificationRecordDTO[]> {
    const { notificationsBaseUrl } = this.endpointProvider.getEndpoints();
    const response = await this.httpClient(notificationsBaseUrl, {
      method: 'GET',
      headers: this.buildHeaders(token, false)
    });

    if (!response.ok) {
      throw new Error(
        `Error HTTP ${response.status} al consultar historial en MS-08 Notificaciones`
      );
    }

    return (await response.json()) as NotificationRecordDTO[];
  }

  async sendWelcome(
    payload: WelcomeNotificationPayload,
    token?: string
  ): Promise<NotificationRecordDTO> {
    const { notificationsBaseUrl } = this.endpointProvider.getEndpoints();
    const response = await this.httpClient(`${notificationsBaseUrl}/welcome`, {
      method: 'POST',
      headers: this.buildHeaders(token, true),
      body: JSON.stringify(payload)
    });

    if (!response.ok) {
      throw new Error(
        `Error HTTP ${response.status} al disparar bienvenida en MS-08 Notificaciones`
      );
    }

    return (await response.json()) as NotificationRecordDTO;
  }

  private buildHeaders(
    token: string | undefined,
    includeJsonContentType: boolean
  ): Record<string, string> {
    const headers: Record<string, string> = {
      Accept: 'application/json',
      traceparent: this.traceparentFactory()
    };
    if (includeJsonContentType) {
      headers['Content-Type'] = 'application/json';
    }
    if (token && token.trim().length > 0) {
      headers.Authorization = `Bearer ${token}`;
    }
    return headers;
  }
}
