export type UserRole = 'ADMIN' | 'JEFE' | 'EMPLEADO' | 'CLIENTE';

export interface RegisterRequest {
  fullName: string;
  email: string;
  password: string;
  role: 'CLIENTE' | 'ADMIN';
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  token: string;
  email: string;
  fullName: string;
  role: string;
  sub?: string;
  tokenVersion?: number;
  synced?: boolean;
  idToken?: string;
  refreshToken?: string;
}

export interface AuthMeResponse {
  sub: string;
  email: string;
  role: UserRole | string;
  tokenVersion: number;
  synced: boolean;
}

export interface SyncProfileRequest {
  fullName?: string;
}

export interface AcceptInvitationRequest {
  token: string;
  email: string;
  fullName: string;
  password: string;
}

export interface AcceptInvitationResponse {
  id: number;
  email: string;
  fullName: string;
  role: string;
  status: string;
}

export interface CreateInvitationRequest {
  email: string;
  role: 'JEFE' | 'EMPLEADO';
}

export type InvitationSagaState =
  | 'PENDING'
  | 'PROCESSING'
  | 'COMPLETED'
  | 'COMPENSATION_REQUIRED'
  | 'FAILED';

export interface InvitationSummary {
  id: number;
  email: string;
  role: string;
  sagaState: InvitationSagaState | string;
  attemptCount: number;
  invitedBy: string;
  expiresAt: string;
  lastError: string;
}

export interface AdminUserSummary {
  id: number;
  email: string;
  fullName: string;
  role: UserRole | string;
  status: string;
  tokenVersion: number;
}

export interface NotificationRecord {
  timestamp: string;
  fullName: string;
  message: string;
  event: string;
  email: string;
  role: string;
  status: string;
}

export interface ProductMock {
  id: string;
  brand: string;
  name: string;
  specs: string;
  category: 'PROTEÍNAS' | 'CREATINAS' | 'PRE-ENTRENOS' | 'VITAMINAS';
  price: number;
  stockStatus: 'EN_STOCK' | 'PREVENTA';
  stockLabel: string;
  imageBg: string;
  imageUrl: string;
  imageAlt: string;
}
