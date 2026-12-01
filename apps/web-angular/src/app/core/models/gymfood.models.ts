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
}