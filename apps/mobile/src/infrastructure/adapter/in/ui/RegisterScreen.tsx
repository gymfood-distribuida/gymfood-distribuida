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
import { USER_ROLES, UserRole } from '../../../../domain/model/UserRole';
import { UserSession } from '../../../../domain/model/UserSession';
import { RegisterUseCase } from '../../../../domain/port/in/RegisterUseCase';
import { GymFoodTheme } from './theme';

export interface RegisterScreenProps {
  registerUseCase: RegisterUseCase;
  environment: 'local' | 'cloud';
  endpointLabel: string;
  endpointUrl: string;
  onToggleEnvironment: () => void;
  onRegisterSuccess: (session: UserSession) => void;
  onNavigateToLogin: () => void;
}

const ROLE_LABELS: Record<UserRole, string> = {
  CLIENTE: 'CLIENTE (Atleta)',
  JEFE: 'JEFE (Operación)',
  ADMIN: 'ADMIN (Panel)'
};

export function RegisterScreen({
  registerUseCase,
  environment,
  endpointLabel,
  endpointUrl,
  onToggleEnvironment,
  onRegisterSuccess,
  onNavigateToLogin
}: RegisterScreenProps): React.JSX.Element {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<UserRole>('CLIENTE');
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleRegister = async (): Promise<void> => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const session = await registerUseCase.register({
        fullName,
        email,
        password,
        role
      });
      onRegisterSuccess(session);
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : 'Error al registrar usuario en MS-01.';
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
      <View style={styles.headerCard}>
        <Text style={styles.brandText}>
          GYM<Text style={styles.brandRed}>FOOD</Text>
        </Text>
        <Text style={styles.headerTitle}>CREA TU CUENTA DE ATLETA</Text>
        <Text style={styles.headerSubtitle}>
          Registro en MS-01 Auth con emisión automática de bienvenida hacia MS-08
          + n8n.
        </Text>
      </View>

      <View style={styles.envCard}>
        <View style={styles.envInfo}>
          <Text style={styles.envTitle}>ENTORNO: {endpointLabel.toUpperCase()}</Text>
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
        <View style={styles.tabRow}>
          <Pressable
            onPress={onNavigateToLogin}
            style={styles.tab}
            accessibilityRole="button"
          >
            <Text style={styles.tabText}>INICIAR SESIÓN</Text>
          </Pressable>
          <View style={[styles.tab, styles.tabActive]}>
            <Text style={[styles.tabText, styles.tabTextActive]}>
              CREAR CUENTA
            </Text>
          </View>
        </View>

        {errorMsg ? (
          <View style={styles.errorBanner}>
            <Text style={styles.errorText}>{errorMsg}</Text>
          </View>
        ) : null}

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>NOMBRE COMPLETO</Text>
          <TextInput
            value={fullName}
            onChangeText={setFullName}
            placeholder="Ej. Esteban Paredes"
            placeholderTextColor={GymFoodTheme.colors.zincMuted}
            style={styles.input}
          />
        </View>

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>CORREO ELECTRÓNICO</Text>
          <TextInput
            value={email}
            onChangeText={setEmail}
            placeholder="esteban@gymfood.com"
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
            placeholder="Mínimo 6 caracteres"
            placeholderTextColor={GymFoodTheme.colors.zincMuted}
            secureTextEntry
            style={styles.input}
          />
        </View>

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>ROL DE CUENTA</Text>
          <View style={styles.roleRow}>
            {USER_ROLES.map((item) => {
              const selected = role === item;
              return (
                <Pressable
                  key={item}
                  onPress={() => setRole(item)}
                  style={[styles.roleChip, selected && styles.roleChipActive]}
                  accessibilityRole="button"
                >
                  <Text
                    style={[
                      styles.roleChipText,
                      selected && styles.roleChipTextActive
                    ]}
                  >
                    {ROLE_LABELS[item]}
                  </Text>
                </Pressable>
              );
            })}
          </View>
        </View>

        <Pressable
          onPress={handleRegister}
          disabled={loading}
          style={[styles.submitButton, loading && styles.submitButtonDisabled]}
          accessibilityRole="button"
        >
          {loading ? (
            <View style={styles.loadingRow}>
              <ActivityIndicator color={GymFoodTheme.colors.white} size="small" />
              <Text style={styles.submitButtonText}>
                REGISTRANDO EN MS-01...
              </Text>
            </View>
          ) : (
            <Text style={styles.submitButtonText}>
              ACTIVAR MI CUENTA GYMFOOD →
            </Text>
          )}
        </Pressable>

        <View style={styles.infoNote}>
          <Text style={styles.infoNoteText}>
            Al registrarte se invocará automáticamente MS-08 para despachar tu
            notificación de bienvenida hacia n8n.
          </Text>
        </View>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  scrollContent: {
    padding: 16,
    gap: 14
  },
  headerCard: {
    backgroundColor: GymFoodTheme.colors.black,
    borderRadius: GymFoodTheme.radius.md,
    padding: 18
  },
  brandText: {
    fontSize: 24,
    fontWeight: '900',
    color: GymFoodTheme.colors.white,
    letterSpacing: 1,
    marginBottom: 8
  },
  brandRed: {
    color: GymFoodTheme.colors.red
  },
  headerTitle: {
    color: GymFoodTheme.colors.white,
    fontSize: 20,
    fontWeight: '800',
    marginBottom: 4
  },
  headerSubtitle: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 12,
    lineHeight: 17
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
    color: GymFoodTheme.colors.text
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
    borderBottomColor: GymFoodTheme.colors.border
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
  roleRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8
  },
  roleChip: {
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 10,
    paddingVertical: 8,
    backgroundColor: GymFoodTheme.colors.bg
  },
  roleChipActive: {
    borderColor: GymFoodTheme.colors.red,
    backgroundColor: GymFoodTheme.colors.black
  },
  roleChipText: {
    fontSize: 11,
    fontWeight: '700',
    color: GymFoodTheme.colors.text
  },
  roleChipTextActive: {
    color: GymFoodTheme.colors.white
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
  },
  infoNote: {
    backgroundColor: GymFoodTheme.colors.bg,
    padding: 10,
    borderRadius: GymFoodTheme.radius.sm
  },
  infoNoteText: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted,
    lineHeight: 16
  }
});
