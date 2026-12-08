import React, { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View
} from 'react-native';
import { NotificationRecord } from '../../../../domain/model/NotificationRecord';
import { UserSession } from '../../../../domain/model/UserSession';
import { GetNotificationsUseCase } from '../../../../domain/port/in/GetNotificationsUseCase';
import { LogoutUseCase } from '../../../../domain/port/in/LogoutUseCase';
import { GymFoodTheme } from './theme';

export interface DashboardNotificationsScreenProps {
  session: UserSession;
  getNotificationsUseCase: GetNotificationsUseCase;
  logoutUseCase: LogoutUseCase;
  environment: 'local' | 'cloud';
  endpointLabel: string;
  notificationsUrl: string;
  onToggleEnvironment: () => void;
  onLoggedOut: () => void;
}

function maskJwt(token: string): string {
  if (token.length <= 28) {
    return token;
  }
  return `${token.slice(0, 18)}...${token.slice(-10)}`;
}

export function DashboardNotificationsScreen({
  session,
  getNotificationsUseCase,
  logoutUseCase,
  environment,
  endpointLabel,
  notificationsUrl,
  onToggleEnvironment,
  onLoggedOut
}: DashboardNotificationsScreenProps): React.JSX.Element {
  const [records, setRecords] = useState<NotificationRecord[]>([]);
  const [welcomeRecord, setWelcomeRecord] = useState<NotificationRecord | null>(
    null
  );
  const [loading, setLoading] = useState(false);
  const [sendingTest, setSendingTest] = useState(false);
  const [showFullToken, setShowFullToken] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const history = await getNotificationsUseCase.getHistory(session.token);
      setRecords(history);
      const userWelcome =
        history.find(
          (item) =>
            item.email.trim().toLowerCase() ===
              session.email.trim().toLowerCase() && item.isWelcomeEvent()
        ) ?? null;
      setWelcomeRecord(userWelcome);
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : 'No se pudo consultar MS-08 Notificaciones.';
      setErrorMsg(message);
    } finally {
      setLoading(false);
    }
  }, [getNotificationsUseCase, session.email, session.token]);

  useEffect(() => {
    void loadNotifications();
  }, [loadNotifications]);

  const handleSendTestWelcome = async (): Promise<void> => {
    setSendingTest(true);
    setErrorMsg(null);
    try {
      await getNotificationsUseCase.sendTestWelcome(session);
      await loadNotifications();
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : 'No se pudo disparar la notificación de prueba.';
      setErrorMsg(message);
    } finally {
      setSendingTest(false);
    }
  };

  const handleLogout = async (): Promise<void> => {
    await logoutUseCase.logout();
    onLoggedOut();
  };

  return (
    <ScrollView contentContainerStyle={styles.scrollContent}>
      <View style={styles.sessionCard}>
        <View style={styles.sessionTopRow}>
          <View style={styles.userIdentity}>
            <Text style={styles.brandMini}>
              GYM<Text style={styles.brandRed}>FOOD</Text> · SESIÓN ACTIVA
            </Text>
            <Text style={styles.userName}>{session.fullName}</Text>
            <Text style={styles.userEmail}>{session.email}</Text>
          </View>
          <View style={styles.roleBadge}>
            <Text style={styles.roleBadgeText}>{session.role}</Text>
          </View>
        </View>

        <View style={styles.tokenBox}>
          <View style={styles.tokenHeader}>
            <Text style={styles.tokenLabel}>JWT ACTIVO (MS-01 AUTH)</Text>
            <Pressable
              onPress={() => setShowFullToken((prev) => !prev)}
              accessibilityRole="button"
            >
              <Text style={styles.tokenToggle}>
                {showFullToken ? 'Ocultar' : 'Ver completo'}
              </Text>
            </Pressable>
          </View>
          <Text style={styles.tokenValue} selectable>
            {showFullToken ? session.token : maskJwt(session.token)}
          </Text>
        </View>

        <View style={styles.sessionActions}>
          <Pressable
            onPress={onToggleEnvironment}
            style={styles.envToggleBtn}
            accessibilityRole="button"
          >
            <Text style={styles.envToggleText}>
              {environment === 'local' ? 'LOCAL (:8088)' : 'AWS CLOUD (ALB)'} ·{' '}
              {endpointLabel}
            </Text>
          </Pressable>
          <Pressable
            onPress={handleLogout}
            style={styles.logoutButton}
            accessibilityRole="button"
          >
            <Text style={styles.logoutButtonText}>CERRAR SESIÓN</Text>
          </Pressable>
        </View>
      </View>

      <View style={styles.welcomeCard}>
        <View style={styles.sectionHeader}>
          <Text style={styles.sectionTag}>EVENTO DE BIENVENIDA · MS-08</Text>
          <View
            style={[
              styles.statusBadge,
              welcomeRecord?.isDeliveredToN8n()
                ? styles.statusGreen
                : styles.statusYellow
            ]}
          >
            <Text
              style={[
                styles.statusText,
                welcomeRecord?.isDeliveredToN8n()
                  ? styles.statusTextGreen
                  : styles.statusTextYellow
              ]}
            >
              {welcomeRecord ? welcomeRecord.status : 'SIN REGISTRO EN MEMORIA'}
            </Text>
          </View>
        </View>

        {welcomeRecord ? (
          <View style={styles.welcomeBody}>
            <Text style={styles.welcomeMessage}>{welcomeRecord.message}</Text>
            <Text style={styles.welcomeMeta}>
              Evento: {welcomeRecord.event} · Rol: {welcomeRecord.role} ·{' '}
              {welcomeRecord.timestamp}
            </Text>
          </View>
        ) : (
          <Text style={styles.emptyWelcomeText}>
            No se encontró un evento USER_REGISTERED reciente para {session.email}
            en {notificationsUrl}. Puedes disparar uno de prueba ahora.
          </Text>
        )}

        <View style={styles.actionRow}>
          <Pressable
            onPress={handleSendTestWelcome}
            disabled={sendingTest}
            style={[styles.primaryButton, sendingTest && styles.buttonDisabled]}
            accessibilityRole="button"
          >
            <Text style={styles.primaryButtonText}>
              {sendingTest
                ? 'ENVIANDO A N8N...'
                : '+ DISPARAR ALERTA DE BIENVENIDA'}
            </Text>
          </Pressable>
          <Pressable
            onPress={loadNotifications}
            disabled={loading}
            style={styles.outlineButton}
            accessibilityRole="button"
          >
            <Text style={styles.outlineButtonText}>ACTUALIZAR</Text>
          </Pressable>
        </View>
      </View>

      {errorMsg ? (
        <View style={styles.errorBanner}>
          <Text style={styles.errorText}>{errorMsg}</Text>
        </View>
      ) : null}

      <View style={styles.historySection}>
        <Text style={styles.historyTitle}>
          HISTORIAL DE NOTIFICACIONES ({records.length})
        </Text>
        {loading ? (
          <View style={styles.loaderBox}>
            <ActivityIndicator color={GymFoodTheme.colors.red} />
            <Text style={styles.loaderText}>
              Consultando MS-08 Notificaciones...
            </Text>
          </View>
        ) : records.length === 0 ? (
          <View style={styles.emptyHistoryCard}>
            <Text style={styles.emptyHistoryTitle}>
              AÚN NO HAY NOTIFICACIONES EN MEMORIA
            </Text>
            <Text style={styles.emptyHistoryText}>
              Registra una cuenta o dispara una alerta de bienvenida para
              visualizar la integración con n8n.
            </Text>
          </View>
        ) : (
          records.map((item, idx) => (
            <View
              key={`${item.timestamp}-${item.email}-${idx}`}
              style={styles.recordCard}
            >
              <View style={styles.recordHeader}>
                <View style={styles.eventChip}>
                  <Text style={styles.eventChipText}>{item.event}</Text>
                </View>
                <View
                  style={[
                    styles.statusBadge,
                    item.isDeliveredToN8n()
                      ? styles.statusGreen
                      : styles.statusYellow
                  ]}
                >
                  <Text
                    style={[
                      styles.statusText,
                      item.isDeliveredToN8n()
                        ? styles.statusTextGreen
                        : styles.statusTextYellow
                    ]}
                  >
                    {item.status}
                  </Text>
                </View>
              </View>
              <Text style={styles.recordUser}>
                {item.fullName} · {item.email} ({item.role})
              </Text>
              <Text style={styles.recordMessage}>{item.message}</Text>
              <Text style={styles.recordTimestamp}>{item.timestamp}</Text>
            </View>
          ))
        )}
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  scrollContent: {
    padding: 16,
    gap: 14
  },
  sessionCard: {
    backgroundColor: GymFoodTheme.colors.black,
    borderRadius: GymFoodTheme.radius.md,
    padding: 18,
    gap: 12
  },
  sessionTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    gap: 10
  },
  userIdentity: {
    flex: 1
  },
  brandMini: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 10,
    fontWeight: '800',
    letterSpacing: 1,
    marginBottom: 4
  },
  brandRed: {
    color: GymFoodTheme.colors.red
  },
  userName: {
    color: GymFoodTheme.colors.white,
    fontSize: 20,
    fontWeight: '800'
  },
  userEmail: {
    color: GymFoodTheme.colors.zincMuted,
    fontSize: 12
  },
  roleBadge: {
    backgroundColor: GymFoodTheme.colors.greenBg,
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: GymFoodTheme.radius.sm
  },
  roleBadgeText: {
    color: GymFoodTheme.colors.greenText,
    fontSize: 11,
    fontWeight: '800'
  },
  tokenBox: {
    backgroundColor: GymFoodTheme.colors.dark,
    borderRadius: GymFoodTheme.radius.sm,
    padding: 10,
    gap: 4
  },
  tokenHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center'
  },
  tokenLabel: {
    color: GymFoodTheme.colors.zincMuted,
    fontSize: 10,
    fontWeight: '700'
  },
  tokenToggle: {
    color: GymFoodTheme.colors.yellow,
    fontSize: 11,
    fontWeight: '700'
  },
  tokenValue: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 11,
    fontFamily: 'monospace'
  },
  sessionActions: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8,
    flexWrap: 'wrap'
  },
  envToggleBtn: {
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.muted,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 10,
    paddingVertical: 7
  },
  envToggleText: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 10,
    fontWeight: '700'
  },
  logoutButton: {
    backgroundColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 14,
    paddingVertical: 8
  },
  logoutButtonText: {
    color: GymFoodTheme.colors.white,
    fontSize: 11,
    fontWeight: '800'
  },
  welcomeCard: {
    backgroundColor: GymFoodTheme.colors.white,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderLeftWidth: 5,
    borderLeftColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.md,
    padding: 16,
    gap: 10
  },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    flexWrap: 'wrap',
    gap: 8
  },
  sectionTag: {
    fontSize: 11,
    fontWeight: '800',
    color: GymFoodTheme.colors.text
  },
  statusBadge: {
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: GymFoodTheme.radius.sm
  },
  statusGreen: {
    backgroundColor: GymFoodTheme.colors.greenBg
  },
  statusYellow: {
    backgroundColor: GymFoodTheme.colors.yellow
  },
  statusText: {
    fontSize: 10,
    fontWeight: '800'
  },
  statusTextGreen: {
    color: GymFoodTheme.colors.greenText
  },
  statusTextYellow: {
    color: GymFoodTheme.colors.black
  },
  welcomeBody: {
    gap: 4
  },
  welcomeMessage: {
    fontSize: 14,
    fontWeight: '600',
    color: GymFoodTheme.colors.text
  },
  welcomeMeta: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted
  },
  emptyWelcomeText: {
    fontSize: 12,
    color: GymFoodTheme.colors.muted,
    lineHeight: 18
  },
  actionRow: {
    flexDirection: 'row',
    gap: 8,
    flexWrap: 'wrap'
  },
  primaryButton: {
    backgroundColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 12,
    paddingVertical: 9
  },
  buttonDisabled: {
    opacity: 0.7
  },
  primaryButtonText: {
    color: GymFoodTheme.colors.white,
    fontSize: 11,
    fontWeight: '800'
  },
  outlineButton: {
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.black,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 12,
    paddingVertical: 9,
    backgroundColor: GymFoodTheme.colors.white
  },
  outlineButtonText: {
    color: GymFoodTheme.colors.black,
    fontSize: 11,
    fontWeight: '800'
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
  historySection: {
    gap: 10
  },
  historyTitle: {
    fontSize: 13,
    fontWeight: '800',
    color: GymFoodTheme.colors.text
  },
  loaderBox: {
    backgroundColor: GymFoodTheme.colors.white,
    borderRadius: GymFoodTheme.radius.md,
    padding: 20,
    alignItems: 'center',
    gap: 8
  },
  loaderText: {
    fontSize: 12,
    color: GymFoodTheme.colors.muted
  },
  emptyHistoryCard: {
    backgroundColor: GymFoodTheme.colors.white,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.md,
    padding: 22,
    alignItems: 'center',
    gap: 6
  },
  emptyHistoryTitle: {
    fontSize: 14,
    fontWeight: '800',
    color: GymFoodTheme.colors.text
  },
  emptyHistoryText: {
    fontSize: 12,
    color: GymFoodTheme.colors.muted,
    textAlign: 'center'
  },
  recordCard: {
    backgroundColor: GymFoodTheme.colors.white,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderLeftWidth: 4,
    borderLeftColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.md,
    padding: 14,
    gap: 6
  },
  recordHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8
  },
  eventChip: {
    backgroundColor: GymFoodTheme.colors.black,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 8,
    paddingVertical: 3
  },
  eventChipText: {
    color: GymFoodTheme.colors.white,
    fontSize: 10,
    fontWeight: '800'
  },
  recordUser: {
    fontSize: 13,
    fontWeight: '700',
    color: GymFoodTheme.colors.text
  },
  recordMessage: {
    fontSize: 13,
    color: GymFoodTheme.colors.text
  },
  recordTimestamp: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted
  }
});
