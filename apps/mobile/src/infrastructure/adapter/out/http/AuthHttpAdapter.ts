import { AuthCredentials } from '../../../../domain/model/AuthCredentials';
import { RegisterData } from '../../../../domain/model/RegisterData';
import { AuthResponseDTO } from '../../../../domain/model/UserSession';
import { AuthGatewayPort } from '../../../../domain/port/out/AuthGatewayPort';
import { ApiEndpointProvider } from '../config/ApiEndpointStrategy';
import { createTraceparent } from './TraceContext';

export type FetchLike = (
  input: string,
  init?: RequestInit
) => Promise<Response>;

interface ApiErrorBody {
  message?: string;
  error?: string;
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
      let message = `Error HTTP ${response.status} al comunicarse con MS-01 Auth`;
      try {
        const errorBody = (await response.json()) as ApiErrorBody;
        message = errorBody.message || errorBody.error || message;
      } catch {
        // Mantiene mensaje por defecto si la respuesta no trae JSON
      }
      throw new Error(message);
    }

    return (await response.json()) as AuthResponseDTO;
  }
}
