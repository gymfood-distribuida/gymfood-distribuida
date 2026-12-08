import React, { useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View
} from 'react-native';
import { UserSession } from '../../../../domain/model/UserSession';
import { LoginUseCase } from '../../../../domain/port/in/LoginUseCase';
import { GymFoodTheme } from './theme';

export interface LoginScreenProps {
  loginUseCase: LoginUseCase;
  environment: 'local' | 'cloud';
  endpointLabel: string;
  endpointUrl: string;
  onToggleEnvironment: () => void;
  onLoginSuccess: (session: UserSession) => void;
  onNavigateToRegister: () => void;
}

export function LoginScreen({
  loginUseCase,
  environment,
  endpointLabel,
  endpointUrl,
  onToggleEnvironment,
  onLoginSuccess,
  onNavigateToRegister
}: LoginScreenProps): React.JSX.Element {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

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
      contentContainerStyle={styles.scrollContent}
      keyboardShouldPersistTaps="handled"
    >
      <View style={styles.heroCard}>
        <View style={styles.heroHeader}>
          <Text style={styles.brandText}>
            GYM<Text style={styles.brandRed}>FOOD</Text>
          </Text>
          <View style={styles.verifiedBadge}>
            <Text style={styles.verifiedBadgeText}>UIO · MOBILE</Text>
          </View>
        </View>
        <Text style={styles.heroTitle}>
          ENTRENA CON EL RESPALDO DE NUTRICIÓN REAL
        </Text>
        <Text style={styles.heroSubtitle}>
          Conexión directa a MS-01 Auth y auditoría en vivo de MS-08 + n8n con
          trazabilidad OpenTelemetry.
        </Text>
      </View>

      <View style={styles.envCard}>
        <View style={styles.envInfo}>
          <Text style={styles.envTitle}>ENTORNO ACTIVO: {endpointLabel.toUpperCase()}</Text>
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
            {environment === 'local' ? 'Cambiar a AWS' : 'Cambiar a Local'}
          </Text>
        </Pressable>
      </View>

      <View style={styles.formCard}>
        <View style={styles.tabRow}>
          <View style={[styles.tab, styles.tabActive]}>
            <Text style={[styles.tabText, styles.tabTextActive]}>
              INICIAR SESIÓN
            </Text>
          </View>
          <Pressable
            onPress={onNavigateToRegister}
            style={styles.tab}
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

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>CORREO ELECTRÓNICO</Text>
          <TextInput
            value={email}
            onChangeText={setEmail}
            placeholder="tu.correo@gymfood.com"
            placeholderTextColor={GymFoodTheme.colors.zincMuted}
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
            placeholderTextColor={GymFoodTheme.colors.zincMuted}
            secureTextEntry
            style={styles.input}
          />
        </View>

        <Pressable
          onPress={handleSubmit}
          disabled={loading}
          style={[styles.submitButton, loading && styles.submitButtonDisabled]}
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
  scrollContent: {
    padding: 16,
    gap: 14
  },
  heroCard: {
    backgroundColor: GymFoodTheme.colors.black,
    borderRadius: GymFoodTheme.radius.md,
    padding: 20
  },
  heroHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 12
  },
  brandText: {
    fontSize: 26,
    fontWeight: '900',
    color: GymFoodTheme.colors.white,
    letterSpacing: 1
  },
  brandRed: {
    color: GymFoodTheme.colors.red
  },
  verifiedBadge: {
    backgroundColor: GymFoodTheme.colors.greenBg,
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.sm
  },
  verifiedBadgeText: {
    color: GymFoodTheme.colors.greenText,
    fontSize: 10,
    fontWeight: '800'
  },
  heroTitle: {
    color: GymFoodTheme.colors.white,
    fontSize: 22,
    fontWeight: '800',
    lineHeight: 26,
    marginBottom: 8
  },
  heroSubtitle: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 12,
    lineHeight: 18
  },
  envCard: {
    backgroundColor: GymFoodTheme.colors.white,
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
  envTitle: {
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
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.black,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 10,
    paddingVertical: 6
  },
  envButtonText: {
    fontSize: 11,
    fontWeight: '700',
    color: GymFoodTheme.colors.black
  },
  formCard: {
    backgroundColor: GymFoodTheme.colors.white,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.md,
    padding: 20,
    gap: 14
  },
  tabRow: {
    flexDirection: 'row',
    borderBottomWidth: 2,
    borderBottomColor: GymFoodTheme.colors.border,
    marginBottom: 4
  },
  tab: {
    flex: 1,
    paddingVertical: 10,
    alignItems: 'center',
    borderBottomWidth: 3,
    borderBottomColor: 'transparent'
  },
  tabActive: {
    borderBottomColor: GymFoodTheme.colors.red
  },
  tabText: {
    fontSize: 12,
    fontWeight: '800',
    color: GymFoodTheme.colors.muted
  },
  tabTextActive: {
    color: GymFoodTheme.colors.black
  },
  errorBanner: {
    backgroundColor: GymFoodTheme.colors.redBg,
    padding: 10,
    borderRadius: GymFoodTheme.radius.sm
  },
  errorText: {
    color: GymFoodTheme.colors.redText,
    fontSize: 12,
    fontWeight: '600'
  },
  fieldGroup: {
    gap: 6
  },
  label: {
    fontSize: 11,
    fontWeight: '700',
    color: GymFoodTheme.colors.text
  },
  input: {
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    color: GymFoodTheme.colors.text,
    backgroundColor: GymFoodTheme.colors.white
  },
  submitButton: {
    backgroundColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.sm,
    paddingVertical: 13,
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
