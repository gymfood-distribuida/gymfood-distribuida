export interface NotificationRecordDTO {
  event: string;
  email: string;
  fullName: string;
  role: string;
  message: string;
  timestamp: string;
  status: string;
}

export class NotificationRecord {
  private constructor(
    public readonly event: string,
    public readonly email: string,
    public readonly fullName: string,
    public readonly role: string,
    public readonly message: string,
    public readonly timestamp: string,
    public readonly status: string
  ) {}

  static fromPayload(payload: NotificationRecordDTO): NotificationRecord {
    return new NotificationRecord(
      payload.event ?? 'USER_REGISTERED',
      payload.email ?? '',
      payload.fullName ?? '',
      payload.role ?? 'CLIENTE',
      payload.message ?? '',
      payload.timestamp ?? '',
      payload.status ?? 'PENDIENTE'
    );
  }

  isDeliveredToN8n(): boolean {
    return this.status === 'ENVIADO_A_N8N';
  }

  isWelcomeEvent(): boolean {
    return this.event === 'USER_REGISTERED';
  }
}
