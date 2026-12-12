import { AuthCredentials } from '../../../../domain/model/AuthCredentials';
import { RegisterData } from '../../../../domain/model/RegisterData';
import { AuthResponseDTO } from '../../../../domain/model/UserSession';
import {
  AuthGatewayPort,
  CognitoPkceExchangeCommand
} from '../../../../domain/port/out/AuthGatewayPort';
import { ApiEndpointProvider } from '../config/ApiEndpointStrategy';
import { createTraceparent } from './TraceContext';

export type FetchLike = (
  input: string,
  init?: RequestInit
) => Promise<Response>;

interface ApiErrorBody {
  message?: string;
  error?: string;
  error_description?: string;
}

interface CognitoTokenResponse {
  access_token?: string;
  id_token?: string;
  refresh_token?: string;
}

interface AuthMeResponse {
  sub: string;
  email: string;
  role: string;
  tokenVersion: number;
  synced: boolean;
}

export class AuthHttpAdapter implements AuthGatewayPort {
  constructor(
    private readonly endpointProvider: ApiEndpointProvider,
    private readonly httpClient: FetchLike = (input, init) => fetch(input, init),
    private readonly traceparentFactory: () => string = createTraceparent
  ) {}

  async login(credentials: AuthCredentials): Promise<AuthResponseDTO> {
    const { authBaseUrl } = this.endpointProvider.getEndpoints();
    return this.postJson(`${authBaseUrl}/login`, credentials.toPayload());
  }

  async register(data: RegisterData): Promise<AuthResponseDTO> {
    const { authBaseUrl } = this.endpointProvider.getEndpoints();
    return this.postJson(`${authBaseUrl}/register`, data.toPayload());
  }

  async exchangeCognitoCode(
    command: CognitoPkceExchangeCommand
  ): Promise<AuthResponseDTO> {
    const { authBaseUrl, cognito } = this.endpointProvider.getEndpoints();
    const redirectUri = command.redirectUri?.trim() || cognito.redirectUri;

    const formBody = new URLSearchParams({
      grant_type: 'authorization_code',
      client_id: cognito.clientId,
      code: command.code,
      redirect_uri: redirectUri,
      code_verifier: command.codeVerifier
    });

    const tokenRes = await this.httpClient(`${cognito.hostedUiDomain}/oauth2/token`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded',
        Accept: 'application/json'
      },
      body: formBody.toString()
    });

    if (!tokenRes.ok) {
      throw new Error(
        await this.extractErrorMessage(
          tokenRes,
          `Error HTTP ${tokenRes.status} al intercambiar código PKCE con Cognito`
        )
      );
    }

    const tokens = (await tokenRes.json()) as CognitoTokenResponse;
    const accessToken = tokens.access_token?.trim() ?? '';
    if (!accessToken) {
      throw new Error('Cognito no devolvió un access_token válido');
    }

    const idClaims = this.decodeJwtPayload(tokens.id_token);
    const derivedName =
      (typeof idClaims.name === 'string' && idClaims.name.trim()) ||
      (typeof idClaims.email === 'string' && idClaims.email.split('@')[0]) ||
      'Atleta GymFood';

    let me = await this.fetchMe(authBaseUrl, accessToken);
    if (!me.synced) {
      try {
        await this.syncProfile(authBaseUrl, accessToken, derivedName);
      } catch (err) {
        if (tokens.id_token && err instanceof HttpStatusError && err.status === 403) {
          await this.syncProfile(authBaseUrl, tokens.id_token, derivedName);
        } else {
          throw err;
        }
      }
      me = await this.fetchMe(authBaseUrl, accessToken);
    }

    const resolvedEmail =
      me.email?.trim() ||
      (typeof idClaims.email === 'string' ? idClaims.email.trim() : '');

    return {
      token: accessToken,
      email: resolvedEmail,
      fullName:
        (typeof idClaims.name === 'string' && idClaims.name.trim()) ||
        (resolvedEmail ? resolvedEmail.split('@')[0] : derivedName),
      role: me.role
    };
  }

  private async fetchMe(
    authBaseUrl: string,
    bearerToken: string
  ): Promise<AuthMeResponse> {
    const response = await this.httpClient(`${authBaseUrl}/me`, {
      method: 'GET',
      headers: {
        Accept: 'application/json',
        Authorization: `Bearer ${bearerToken}`,
        traceparent: this.traceparentFactory()
      }
    });
    if (!response.ok) {
      throw new HttpStatusError(
        response.status,
        await this.extractErrorMessage(
          response,
          `Error HTTP ${response.status} al consultar /api/auth/me`
        )
      );
    }
    return (await response.json()) as AuthMeResponse;
  }

  private async syncProfile(
    authBaseUrl: string,
    bearerToken: string,
    fullName: string
  ): Promise<void> {
    const response = await this.httpClient(`${authBaseUrl}/sync-profile`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
        Authorization: `Bearer ${bearerToken}`,
        traceparent: this.traceparentFactory()
      },
      body: JSON.stringify({ fullName })
    });
    if (!response.ok) {
      throw new HttpStatusError(
        response.status,
        await this.extractErrorMessage(
          response,
          `Error HTTP ${response.status} al sincronizar perfil en MS-01`
        )
      );
    }
  }

  private async postJson(url: string, body: unknown): Promise<AuthResponseDTO> {
    const response = await this.httpClient(url, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
        traceparent: this.traceparentFactory()
      },
      body: JSON.stringify(body)
    });

    if (!response.ok) {
      throw new Error(
        await this.extractErrorMessage(
          response,
          `Error HTTP ${response.status} al comunicarse con MS-01 Auth`
        )
      );
    }

    return (await response.json()) as AuthResponseDTO;
  }

  private async extractErrorMessage(
    response: Response,
    fallback: string
  ): Promise<string> {
    try {
      const errorBody = (await response.json()) as ApiErrorBody;
      return (
        errorBody.message ||
        errorBody.error_description ||
        errorBody.error ||
        fallback
      );
    } catch {
      return fallback;
    }
  }

  private decodeJwtPayload(token?: string): Record<string, unknown> {
    if (!token || !token.includes('.')) {
      return {};
    }
    try {
      const payload = token.split('.')[1];
      const base64 = payload.replace(/-/g, '+').replace(/_/g, '/');
      const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
      if (typeof atob === 'function') {
        return JSON.parse(atob(padded)) as Record<string, unknown>;
      }
      return {};
    } catch {
      return {};
    }
  }
}

class HttpStatusError extends Error {
  constructor(
    public readonly status: number,
    message: string
  ) {
    super(message);
  }
}
