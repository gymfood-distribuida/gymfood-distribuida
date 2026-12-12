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

const ROLE_DESCRIPTIONS: Record<UserRole, string> = {
  CLIENTE: 'Atleta / Comprador GymFood',
  EMPLEADO: 'Operación de tienda y atención',
  JEFE: 'Operación y control de pedidos',
  ADMIN: 'Administración y auditoría global'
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
      style={styles.scroll}
      contentContainerStyle={styles.scrollContent}
      keyboardShouldPersistTaps="handled"
    >
      <View style={styles.headerCard}>
        <View style={styles.badge}>
          <Text style={styles.badgeText}>ALTA EN MS-01 + EVENTO N8N</Text>
        </View>
        <Text style={styles.headerTitle}>CREA TU CUENTA DE ATLETA</Text>
        <Text style={styles.headerSubtitle}>
          Al activar tu cuenta se emite tu JWT y se dispara tu notificación de
          bienvenida en MS-08.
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
          <Pressable
            onPress={onNavigateToLogin}
            style={styles.tabItem}
            accessibilityRole="button"
          >
            <Text style={styles.tabText}>INICIAR SESIÓN</Text>
          </Pressable>
          <View style={[styles.tabItem, styles.tabItemActive]}>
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
            placeholderTextColor={GymFoodTheme.colors.muted}
            style={styles.input}
          />
        </View>

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>CORREO ELECTRÓNICO</Text>
          <TextInput
            value={email}
            onChangeText={setEmail}
            placeholder="esteban@gymfood.com"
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
            placeholder="Mínimo 6 caracteres"
            placeholderTextColor={GymFoodTheme.colors.muted}
            secureTextEntry
            style={styles.input}
          />
        </View>

        <View style={styles.fieldGroup}>
          <Text style={styles.label}>ROL DE CUENTA</Text>
          <View style={styles.roleSegmentedTrack}>
            {USER_ROLES.map((item) => {
              const selected = role === item;
              return (
                <Pressable
                  key={item}
                  onPress={() => setRole(item)}
                  style={[
                    styles.roleSegment,
                    selected && styles.roleSegmentActive
                  ]}
                  accessibilityRole="button"
                >
                  <Text
                    style={[
                      styles.roleSegmentText,
                      selected && styles.roleSegmentTextActive
                    ]}
                  >
                    {item}
                  </Text>
                </Pressable>
              );
            })}
          </View>
          <Text style={styles.roleHint}>{ROLE_DESCRIPTIONS[role]}</Text>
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
            El registro publica el evento USER_REGISTERED hacia MS-08 para su
            despacho automático en n8n.
          </Text>
        </View>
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
  headerCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderLeftWidth: 4,
    borderLeftColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 18,
    gap: 8
  },
  badge: {
    alignSelf: 'flex-start',
    backgroundColor: GymFoodTheme.colors.emeraldBg,
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.sm
  },
  badgeText: {
    color: GymFoodTheme.colors.emerald,
    fontSize: 9,
    fontWeight: '800',
    letterSpacing: 0.5
  },
  headerTitle: {
    color: GymFoodTheme.colors.white,
    fontSize: 20,
    fontWeight: '900'
  },
  headerSubtitle: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 12,
    lineHeight: 17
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
  roleSegmentedTrack: {
    flexDirection: 'row',
    backgroundColor: GymFoodTheme.colors.appBg,
    borderRadius: GymFoodTheme.radius.md,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    padding: 4,
    gap: 4
  },
  roleSegment: {
    flex: 1,
    paddingVertical: 9,
    borderRadius: GymFoodTheme.radius.sm,
    alignItems: 'center'
  },
  roleSegmentActive: {
    backgroundColor: GymFoodTheme.colors.red
  },
  roleSegmentText: {
    fontSize: 11,
    fontWeight: '800',
    color: GymFoodTheme.colors.muted,
    letterSpacing: 0.4
  },
  roleSegmentTextActive: {
    color: GymFoodTheme.colors.white
  },
  roleHint: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted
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
  },
  infoNote: {
    backgroundColor: GymFoodTheme.colors.cardElevated,
    borderRadius: GymFoodTheme.radius.sm,
    padding: 10
  },
  infoNoteText: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted,
    lineHeight: 16
  }
});
