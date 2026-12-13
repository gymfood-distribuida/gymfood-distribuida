export type ApiEnvironment = 'local' | 'cloud';

export interface CognitoMobileConfig {
  readonly region: string;
  readonly userPoolId: string;
  readonly clientId: string;
  readonly hostedUiDomain: string;
  readonly redirectUri: string;
}

export interface ApiEndpoints {
  readonly environment: ApiEnvironment;
  readonly label: string;
  readonly authBaseUrl: string;
  readonly notificationsBaseUrl: string;
  readonly isConfigured: boolean;
  readonly cognito: CognitoMobileConfig;
}

export interface ApiEndpointStrategy {
  readonly environment: ApiEnvironment;
  resolve(): ApiEndpoints;
}

export interface ApiEndpointProvider {
  getEndpoints(): ApiEndpoints;
}

const DEFAULT_COGNITO_CONFIG: CognitoMobileConfig = {
  region: 'us-east-1',
  userPoolId: 'us-east-1_tpDmSufWT',
  clientId: 'ivtlnhmabajs4dn8ace1t4grs',
  hostedUiDomain: 'https://gymfood-qa-690132222328.auth.us-east-1.amazoncognito.com',
  redirectUri: 'gymfood://callback'
};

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
      isConfigured: true,
      cognito: DEFAULT_COGNITO_CONFIG
    };
  }
}

export interface CloudEnvSource {
  EXPO_PUBLIC_AUTH_URL?: string;
  EXPO_PUBLIC_NOTIFICATIONS_URL?: string;
  EXPO_PUBLIC_COGNITO_REDIRECT_URI?: string;
}

const DEFAULT_ALB_PLACEHOLDER = 'http://gymfood-qa-alb-833911226.us-east-1.elb.amazonaws.com';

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
    const redirectOverride =
      this.envSource?.EXPO_PUBLIC_COGNITO_REDIRECT_URI ??
      (typeof process !== 'undefined'
        ? process.env?.EXPO_PUBLIC_COGNITO_REDIRECT_URI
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
      isConfigured: hasAuth && hasNotif,
      cognito: {
        ...DEFAULT_COGNITO_CONFIG,
        redirectUri: redirectOverride?.trim() || DEFAULT_COGNITO_CONFIG.redirectUri
      }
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
