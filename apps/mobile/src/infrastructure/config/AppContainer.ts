import { AuthApplicationService } from '../../application/service/AuthApplicationService';
import { NotificationApplicationService } from '../../application/service/NotificationApplicationService';
import { GetNotificationsUseCase } from '../../domain/port/in/GetNotificationsUseCase';
import { LoginUseCase } from '../../domain/port/in/LoginUseCase';
import { LogoutUseCase } from '../../domain/port/in/LogoutUseCase';
import { RegisterUseCase } from '../../domain/port/in/RegisterUseCase';
import {
  ApiEndpointContext,
  ApiEnvironment
} from '../adapter/out/config/ApiEndpointStrategy';
import { AuthHttpAdapter } from '../adapter/out/http/AuthHttpAdapter';
import { NotificationHttpAdapter } from '../adapter/out/http/NotificationHttpAdapter';
import { SessionStorageAdapter } from '../adapter/out/storage/SessionStorageAdapter';

export interface MobileAppContainer {
  readonly endpointContext: ApiEndpointContext;
  readonly loginUseCase: LoginUseCase;
  readonly registerUseCase: RegisterUseCase;
  readonly logoutUseCase: LogoutUseCase;
  readonly getNotificationsUseCase: GetNotificationsUseCase;
}

function resolveInitialEnvironment(): ApiEnvironment {
  const hasAwsEnv = Boolean(
    typeof process !== 'undefined' &&
      process.env?.EXPO_PUBLIC_AUTH_URL &&
      process.env?.EXPO_PUBLIC_NOTIFICATIONS_URL
  );
  return hasAwsEnv ? 'cloud' : 'local';
}

export function createMobileAppContainer(
  initialEnvironment: ApiEnvironment = resolveInitialEnvironment()
): MobileAppContainer {
  const endpointContext = new ApiEndpointContext(initialEnvironment);
  const authGateway = new AuthHttpAdapter(endpointContext);
  const notificationGateway = new NotificationHttpAdapter(endpointContext);
  const sessionStorage = new SessionStorageAdapter();

  const authService = new AuthApplicationService(authGateway, sessionStorage);
  const notificationService = new NotificationApplicationService(
    notificationGateway
  );

  return {
    endpointContext,
    loginUseCase: authService,
    registerUseCase: authService,
    logoutUseCase: authService,
    getNotificationsUseCase: notificationService
  };
}
