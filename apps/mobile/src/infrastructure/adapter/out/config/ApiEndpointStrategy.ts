export type ApiEnvironment = 'local' | 'cloud';

export interface ApiEndpoints {
  readonly environment: ApiEnvironment;
  readonly label: string;
  readonly authBaseUrl: string;
  readonly notificationsBaseUrl: string;
  readonly isConfigured: boolean;
}

export interface ApiEndpointStrategy {
  readonly environment: ApiEnvironment;
  resolve(): ApiEndpoints;
}

export interface ApiEndpointProvider {
  getEndpoints(): ApiEndpoints;
}

function normalizeServiceUrl(rawUrl: string, apiSuffix: string): string {
  const trimmed = rawUrl.trim().replace(/\/+$/, '');
  if (trimmed.endsWith(apiSuffix)) {
    return trimmed;
  }
  return `${trimmed}${apiSuffix}`;
}

export class LocalApiEndpointStrategy implements ApiEndpointStrategy {
  readonly environment: ApiEnvironment = 'local';

  resolve(): ApiEndpoints {
    return {
      environment: 'local',
      label: 'Local (Docker / localhost)',
      authBaseUrl: 'http://localhost:8081/api/auth',
      notificationsBaseUrl: 'http://localhost:8088/api/notifications',
      isConfigured: true
    };
  }
}

export interface CloudEnvSource {
  EXPO_PUBLIC_AUTH_URL?: string;
  EXPO_PUBLIC_NOTIFICATIONS_URL?: string;
}

const DEFAULT_ALB_PLACEHOLDER = 'https://gymfood-alb.us-east-1.elb.amazonaws.com';

export class CloudAwsApiEndpointStrategy implements ApiEndpointStrategy {
  readonly environment: ApiEnvironment = 'cloud';

  constructor(private readonly envSource?: CloudEnvSource) {}

  resolve(): ApiEndpoints {
    const authEnv =
      this.envSource?.EXPO_PUBLIC_AUTH_URL ??
      (typeof process !== 'undefined' ? process.env?.EXPO_PUBLIC_AUTH_URL : undefined);
    const notifEnv =
      this.envSource?.EXPO_PUBLIC_NOTIFICATIONS_URL ??
      (typeof process !== 'undefined'
        ? process.env?.EXPO_PUBLIC_NOTIFICATIONS_URL
        : undefined);

    const hasAuth = Boolean(authEnv && authEnv.trim().length > 0);
    const hasNotif = Boolean(notifEnv && notifEnv.trim().length > 0);

    return {
      environment: 'cloud',
      label: 'Nube AWS (ALB)',
      authBaseUrl: normalizeServiceUrl(
        hasAuth ? authEnv! : DEFAULT_ALB_PLACEHOLDER,
        '/api/auth'
      ),
      notificationsBaseUrl: normalizeServiceUrl(
        hasNotif ? notifEnv! : DEFAULT_ALB_PLACEHOLDER,
        '/api/notifications'
      ),
      isConfigured: hasAuth && hasNotif
    };
  }
}

export class ApiEndpointContext implements ApiEndpointProvider {
  private readonly strategies: Record<ApiEnvironment, ApiEndpointStrategy>;
  private activeEnvironment: ApiEnvironment;

  constructor(
    initialEnvironment: ApiEnvironment = 'local',
    envSource?: CloudEnvSource
  ) {
    this.strategies = {
      local: new LocalApiEndpointStrategy(),
      cloud: new CloudAwsApiEndpointStrategy(envSource)
    };
    this.activeEnvironment = initialEnvironment;
  }

  setEnvironment(environment: ApiEnvironment): void {
    this.activeEnvironment = environment;
  }

  getEnvironment(): ApiEnvironment {
    return this.activeEnvironment;
  }

  getEndpoints(): ApiEndpoints {
    return this.strategies[this.activeEnvironment].resolve();
  }
}
