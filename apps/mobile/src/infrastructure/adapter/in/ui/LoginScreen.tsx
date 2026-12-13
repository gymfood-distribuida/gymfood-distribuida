import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Linking,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View
} from 'react-native';
import { UserSession } from '../../../../domain/model/UserSession';
import { LoginUseCase } from '../../../../domain/port/in/LoginUseCase';
import { CognitoMobileConfig } from '../../out/config/ApiEndpointStrategy';
import {
  PkceAuthRequest,
  createCognitoPkceRequest
} from '../../out/http/PkceCrypto';
import { GymFoodTheme } from './theme';

export interface LoginScreenProps {
  loginUseCase: LoginUseCase;
  environment: 'local' | 'cloud';
  endpointLabel: string;
  endpointUrl: string;
  cognitoConfig: CognitoMobileConfig;
  onToggleEnvironment: () => void;
  onLoginSuccess: (session: UserSession) => void;
  onNavigateToRegister: () => void;
}

const WEB_PKCE_VERIFIER_KEY = 'gymfood_mobile_pkce_verifier';
const WEB_PKCE_STATE_KEY = 'gymfood_mobile_pkce_state';

function parseCallbackParams(url: string): {
  code: string | null;
  state: string | null;
  error: string | null;
} {
  try {
    const queryIndex = url.indexOf('?');
    if (queryIndex < 0) {
      return { code: null, state: null, error: null };
    }
    const query = url.slice(queryIndex + 1).split('#')[0];
    const params = new URLSearchParams(query);
    return {
      code: params.get('code'),
      state: params.get('state'),
      error: params.get('error_description') || params.get('error')
    };
  } catch {
    return { code: null, state: null, error: null };
  }
}

export function LoginScreen({
  loginUseCase,
  environment,
  endpointLabel,
  endpointUrl,
  cognitoConfig,
  onToggleEnvironment,
  onLoginSuccess,
  onNavigateToRegister
}: LoginScreenProps): React.JSX.Element {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [pkceLoading, setPkceLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const pendingPkceRef = useRef<PkceAuthRequest | null>(null);

  const completeCognitoCallback = useCallback(
    async (callbackUrl: string): Promise<void> => {
      const { code, state, error } = parseCallbackParams(callbackUrl);
      if (error) {
        setErrorMsg(error);
        return;
      }
      if (!code) {
        return;
      }

      let codeVerifier = pendingPkceRef.current?.codeVerifier ?? '';
      let expectedState = pendingPkceRef.current?.state ?? '';

      if (!codeVerifier && Platform.OS === 'web' && typeof sessionStorage !== 'undefined') {
        codeVerifier = sessionStorage.getItem(WEB_PKCE_VERIFIER_KEY) ?? '';
        expectedState = sessionStorage.getItem(WEB_PKCE_STATE_KEY) ?? '';
        sessionStorage.removeItem(WEB_PKCE_VERIFIER_KEY);
        sessionStorage.removeItem(WEB_PKCE_STATE_KEY);
      }

      if (!codeVerifier) {
        setErrorMsg('No se encontró el code_verifier PKCE activo para completar el login.');
        return;
      }
      if (expectedState && state !== expectedState) {
        setErrorMsg('Parámetro state PKCE inválido en callback de Cognito.');
        return;
      }

      setPkceLoading(true);
      setErrorMsg(null);
      try {
        const session = await loginUseCase.loginWithCognitoCode({
          code,
          codeVerifier,
          redirectUri: cognitoConfig.redirectUri
        });
        pendingPkceRef.current = null;
        onLoginSuccess(session);
      } catch (err) {
        const message =
          err instanceof Error
            ? err.message
            : 'No se pudo completar el login Cognito PKCE.';
        setErrorMsg(message);
      } finally {
        setPkceLoading(false);
      }
    },
    [cognitoConfig.redirectUri, loginUseCase, onLoginSuccess]
  );

  useEffect(() => {
    const subscription = Linking.addEventListener('url', (event) => {
      void completeCognitoCallback(event.url);
    });

    void Linking.getInitialURL().then((initialUrl) => {
      if (initialUrl) {
        void completeCognitoCallback(initialUrl);
      }
    });

    if (
      Platform.OS === 'web' &&
      typeof window !== 'undefined' &&
      window.location.search.includes('code=')
    ) {
      const currentHref = window.location.href;
      window.history.replaceState(null, '', window.location.pathname);
      void completeCognitoCallback(currentHref);
    }

    return () => {
      subscription.remove();
    };
  }, [completeCognitoCallback]);

  const handleCognitoPkceLogin = async (): Promise<void> => {
    setPkceLoading(true);
    setErrorMsg(null);
    try {
      const request = await createCognitoPkceRequest(cognitoConfig);
      pendingPkceRef.current = request;

      if (Platform.OS === 'web' && typeof sessionStorage !== 'undefined') {
        sessionStorage.setItem(WEB_PKCE_VERIFIER_KEY, request.codeVerifier);
        sessionStorage.setItem(WEB_PKCE_STATE_KEY, request.state);
      }

      await Linking.openURL(request.authorizeUrl);
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : 'No se pudo abrir AWS Cognito Hosted UI.';
      setErrorMsg(message);
    } finally {
      setPkceLoading(false);
    }
  };

  const handleSubmit = async (): Promise<void> => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const session = await loginUseCase.login({ email, password });
      onLoginSuccess(session);
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : 'Credenciales inválidas o servicio MS-01 desconectado.';
      setErrorMsg(message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <ScrollView
      style={styles.scroll}
      contentContainerStyle={styles.scrollContent}
      keyboardShouldPersistTaps="handled"
    >
      <View style={styles.heroCard}>
        <View style={styles.heroTopRow}>
          <View style={styles.accentBadge}>
            <Text style={styles.accentBadgeText}>
              SUPLEMENTOS Y NUTRICIÓN · QUITO
            </Text>
          </View>
          <View style={styles.liveChip}>
            <Text style={styles.liveChipText}>COGNITO PKCE + MS-01</Text>
          </View>
        </View>
        <Text style={styles.heroTitle}>
          POTENCIA REAL <Text style={styles.heroRed}>SIN RELLENOS</Text>
        </Text>
        <Text style={styles.heroSubtitle}>
          Autenticación federada con AWS Cognito PKCE y resolución de rol real
          desde PostgreSQL (CLIENTE, EMPLEADO, JEFE, ADMIN).
        </Text>
      </View>

      <View style={styles.envCard}>
        <View style={styles.envInfo}>
          <Text style={styles.envLabel}>ENTORNO: {endpointLabel.toUpperCase()}</Text>
          <Text style={styles.envUrl} numberOfLines={1}>
            {endpointUrl}
          </Text>
        </View>
        <Pressable
          onPress={onToggleEnvironment}
          style={styles.envButton}
          accessibilityRole="button"
        >
          <Text style={styles.envButtonText}>
            {environment === 'local' ? 'Usar AWS' : 'Usar Local'}
          </Text>
        </Pressable>
      </View>

      <View style={styles.formCard}>
        <View style={styles.segmentedTabs}>
          <View style={[styles.tabItem, styles.tabItemActive]}>
            <Text style={[styles.tabText, styles.tabTextActive]}>
              INICIAR SESIÓN
            </Text>
          </View>
          <Pressable
            onPress={onNavigateToRegister}
            style={styles.tabItem}
            accessibilityRole="button"
          >
            <Text style={styles.tabText}>CREAR CUENTA</Text>
          </Pressable>
        </View>

        {errorMsg ? (
          <View style={styles.errorBanner}>
            <Text style={styles.errorText}>{errorMsg}</Text>
          </View>
        ) : null}

        <Pressable
          onPress={handleCognitoPkceLogin}
          disabled={pkceLoading || loading}
          style={[
            styles.cognitoButton,
            (pkceLoading || loading) && styles.submitButtonDisabled
          ]}
          accessibilityRole="button"
        >
          {pkceLoading ? (
            <View style={styles.loadingRow}>
              <ActivityIndicator color={GymFoodTheme.colors.brandBlack} size="small" />
              <Text style={styles.cognitoButtonText}>
                CONECTANDO CON COGNITO PKCE...
              </Text>
            </View>
          ) : (
            <Text style={styles.cognitoButtonText}>
              INGRESAR CON AWS COGNITO (PKCE) →
            </Text>
          )}
        </Pressable>

        <View style={styles.dividerRow}>
          <View style={styles.dividerLine} />
          <Text style={styles.dividerText}>O ACCESO LOCAL MS-01</Text>
          <View style={styles.dividerLine} />
        </View>

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>CORREO ELECTRÓNICO</Text>
          <TextInput
            value={email}
            onChangeText={setEmail}
            placeholder="tu.correo@gymfood.com"
            placeholderTextColor={GymFoodTheme.colors.muted}
            autoCapitalize="none"
            keyboardType="email-address"
            style={styles.input}
          />
        </View>

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>CONTRASEÑA</Text>
          <TextInput
            value={password}
            onChangeText={setPassword}
            placeholder="••••••••"
            placeholderTextColor={GymFoodTheme.colors.muted}
            secureTextEntry
            style={styles.input}
          />
        </View>

        <Pressable
          onPress={handleSubmit}
          disabled={loading || pkceLoading}
          style={[
            styles.submitButton,
            (loading || pkceLoading) && styles.submitButtonDisabled
          ]}
          accessibilityRole="button"
        >
          {loading ? (
            <View style={styles.loadingRow}>
              <ActivityIndicator color={GymFoodTheme.colors.white} size="small" />
              <Text style={styles.submitButtonText}>
                VALIDANDO CREDENCIALES...
              </Text>
            </View>
          ) : (
            <Text style={styles.submitButtonText}>INGRESAR A GYMFOOD →</Text>
          )}
        </Pressable>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  scroll: {
    flex: 1,
    backgroundColor: GymFoodTheme.colors.appBg
  },
  scrollContent: {
    padding: 16,
    gap: 14,
    paddingBottom: 28
  },
  heroCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderLeftWidth: 4,
    borderLeftColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 18,
    gap: 10
  },
  heroTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8
  },
  accentBadge: {
    backgroundColor: GymFoodTheme.colors.yellowBg,
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.sm
  },
  accentBadgeText: {
    color: GymFoodTheme.colors.yellow,
    fontSize: 9,
    fontWeight: '800',
    letterSpacing: 0.5
  },
  liveChip: {
    backgroundColor: GymFoodTheme.colors.emeraldBg,
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.sm
  },
  liveChipText: {
    color: GymFoodTheme.colors.emerald,
    fontSize: 9,
    fontWeight: '800'
  },
  heroTitle: {
    color: GymFoodTheme.colors.white,
    fontSize: 22,
    fontWeight: '900',
    lineHeight: 26
  },
  heroRed: {
    color: GymFoodTheme.colors.red
  },
  heroSubtitle: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 12,
    lineHeight: 18
  },
  envCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.md,
    padding: 12,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10
  },
  envInfo: {
    flex: 1
  },
  envLabel: {
    fontSize: 10,
    fontWeight: '800',
    color: GymFoodTheme.colors.text,
    marginBottom: 2
  },
  envUrl: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted
  },
  envButton: {
    backgroundColor: GymFoodTheme.colors.cardElevated,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 11,
    paddingVertical: 7
  },
  envButtonText: {
    fontSize: 11,
    fontWeight: '700',
    color: GymFoodTheme.colors.white
  },
  formCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 18,
    gap: 14
  },
  segmentedTabs: {
    flexDirection: 'row',
    backgroundColor: GymFoodTheme.colors.appBg,
    borderRadius: GymFoodTheme.radius.md,
    padding: 4,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border
  },
  tabItem: {
    flex: 1,
    paddingVertical: 9,
    alignItems: 'center',
    borderRadius: GymFoodTheme.radius.sm
  },
  tabItemActive: {
    backgroundColor: GymFoodTheme.colors.red
  },
  tabText: {
    fontSize: 11,
    fontWeight: '800',
    color: GymFoodTheme.colors.muted,
    letterSpacing: 0.4
  },
  tabTextActive: {
    color: GymFoodTheme.colors.white
  },
  errorBanner: {
    backgroundColor: GymFoodTheme.colors.redBg,
    borderWidth: 1,
    borderColor: 'rgba(217, 30, 42, 0.45)',
    padding: 11,
    borderRadius: GymFoodTheme.radius.sm
  },
  errorText: {
    color: GymFoodTheme.colors.redSoftText,
    fontSize: 12,
    fontWeight: '600'
  },
  cognitoButton: {
    backgroundColor: GymFoodTheme.colors.yellow,
    borderRadius: GymFoodTheme.radius.sm,
    paddingVertical: 14,
    alignItems: 'center'
  },
  cognitoButtonText: {
    color: GymFoodTheme.colors.brandBlack,
    fontSize: 12,
    fontWeight: '900',
    letterSpacing: 0.5
  },
  dividerRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8
  },
  dividerLine: {
    flex: 1,
    height: 1,
    backgroundColor: GymFoodTheme.colors.border
  },
  dividerText: {
    fontSize: 10,
    fontWeight: '700',
    color: GymFoodTheme.colors.muted
  },
  fieldGroup: {
    gap: 6
  },
  label: {
    fontSize: 10,
    fontWeight: '800',
    color: GymFoodTheme.colors.zincLight,
    letterSpacing: 0.5
  },
  input: {
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 12,
    paddingVertical: 11,
    fontSize: 14,
    color: GymFoodTheme.colors.white,
    backgroundColor: GymFoodTheme.colors.cardElevated
  },
  submitButton: {
    backgroundColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.sm,
    paddingVertical: 14,
    alignItems: 'center',
    marginTop: 4
  },
  submitButtonDisabled: {
    opacity: 0.7
  },
  loadingRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8
  },
  submitButtonText: {
    color: GymFoodTheme.colors.white,
    fontSize: 13,
    fontWeight: '800',
    letterSpacing: 0.5
  }
});
