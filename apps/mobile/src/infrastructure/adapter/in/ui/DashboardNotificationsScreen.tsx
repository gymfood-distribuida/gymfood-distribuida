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

type BottomTab = 'notifications' | 'profile';

function maskJwt(token: string): string {
  if (token.length <= 28) {
    return token;
  }
  return `${token.slice(0, 18)}...${token.slice(-10)}`;
}

function getInitials(fullName: string): string {
  const parts = fullName.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return 'GF';
  }
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function formatTimestamp(raw: string): string {
  if (!raw) {
    return 'Sin marca de tiempo';
  }
  const parsed = new Date(raw);
  if (Number.isNaN(parsed.getTime())) {
    return raw;
  }
  return parsed.toLocaleString('es-EC', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  });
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
  const [activeTab, setActiveTab] = useState<BottomTab>('notifications');
  const [records, setRecords] = useState<NotificationRecord[]>([]);
  const [welcomeRecord, setWelcomeRecord] = useState<NotificationRecord | null>(
    null
  );
  const [loading, setLoading] = useState(false);
  const [sendingTest, setSendingTest] = useState(false);
  const [showFullToken, setShowFullToken] = useState(false);
  const [copiedToken, setCopiedToken] = useState(false);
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

  const handleCopyToken = async (): Promise<void> => {
    const clipboard = (
      globalThis as { navigator?: { clipboard?: { writeText(text: string): Promise<void> } } }
    ).navigator?.clipboard;
    if (clipboard) {
      try {
        await clipboard.writeText(session.token);
      } catch {
        // Fallback visual cuando el navegador restringe el portapapeles
      }
    }
    setCopiedToken(true);
    setTimeout(() => setCopiedToken(false), 2000);
  };

  const handleLogout = async (): Promise<void> => {
    await logoutUseCase.logout();
    onLoggedOut();
  };

  return (
    <View style={styles.root}>
      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        {activeTab === 'notifications' ? (
          <>
            <View style={styles.compactHeader}>
              <View style={styles.compactIdentity}>
                <Text style={styles.compactGreeting}>
                  HOLA, {session.fullName.toUpperCase()}
                </Text>
                <Text style={styles.compactSub}>
                  {session.email} · ROL {session.role}
                </Text>
              </View>
              <View style={styles.activeSessionPill}>
                <View style={styles.activeDot} />
                <Text style={styles.activeSessionText}>ACTIVO</Text>
              </View>
            </View>

            <View style={styles.welcomeCard}>
              <View style={styles.sectionHeader}>
                <Text style={styles.sectionTag}>
                  EVENTO DE BIENVENIDA · MS-08
                </Text>
                <View
                  style={[
                    styles.statusBadge,
                    welcomeRecord?.isDeliveredToN8n()
                      ? styles.statusEmerald
                      : styles.statusYellow
                  ]}
                >
                  <Text
                    style={[
                      styles.statusText,
                      welcomeRecord?.isDeliveredToN8n()
                        ? styles.statusTextEmerald
                        : styles.statusTextYellow
                    ]}
                  >
                    {welcomeRecord
                      ? welcomeRecord.status
                      : 'SIN REGISTRO EN MEMORIA'}
                  </Text>
                </View>
              </View>

              {welcomeRecord ? (
                <View style={styles.welcomeBody}>
                  <Text style={styles.welcomeMessage}>
                    {welcomeRecord.message}
                  </Text>
                  <Text style={styles.welcomeMeta}>
                    Evento: {welcomeRecord.event} ·{' '}
                    {formatTimestamp(welcomeRecord.timestamp)}
                  </Text>
                </View>
              ) : (
                <Text style={styles.emptyWelcomeText}>
                  {`No se encontró un evento USER_REGISTERED reciente para ${session.email} en ${notificationsUrl}. Puedes disparar uno de prueba ahora.`}
                </Text>
              )}

              <View style={styles.actionRow}>
                <Pressable
                  onPress={handleSendTestWelcome}
                  disabled={sendingTest}
                  style={[
                    styles.primaryButton,
                    sendingTest && styles.buttonDisabled
                  ]}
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
              <View style={styles.historyHeaderRow}>
                <Text style={styles.historyTitle}>
                  AUDITORÍA MS-08 ({records.length})
                </Text>
                <Text style={styles.historyEndpoint} numberOfLines={1}>
                  GET /api/notifications
                </Text>
              </View>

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
                    visualizar la integración en vivo con n8n.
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
                            ? styles.statusEmerald
                            : styles.statusYellow
                        ]}
                      >
                        <Text
                          style={[
                            styles.statusText,
                            item.isDeliveredToN8n()
                              ? styles.statusTextEmerald
                              : styles.statusTextYellow
                          ]}
                        >
                          {item.status}
                        </Text>
                      </View>
                    </View>
                    <Text style={styles.recordUser}>
                      {item.fullName} · {item.role}
                    </Text>
                    <Text style={styles.recordEmail}>{item.email}</Text>
                    <Text style={styles.recordMessage}>{item.message}</Text>
                    <Text style={styles.recordTimestamp}>
                      {formatTimestamp(item.timestamp)}
                    </Text>
                  </View>
                ))
              )}
            </View>
          </>
        ) : (
          <>
            <View style={styles.profileCard}>
              <View style={styles.profileHeader}>
                <View style={styles.avatarCircle}>
                  <Text style={styles.avatarText}>
                    {getInitials(session.fullName)}
                  </Text>
                </View>
                <View style={styles.profileInfo}>
                  <Text style={styles.profileName}>{session.fullName}</Text>
                  <Text style={styles.profileEmail}>{session.email}</Text>
                  <View style={styles.profileBadgesRow}>
                    <View style={styles.rolePill}>
                      <Text style={styles.rolePillText}>{session.role}</Text>
                    </View>
                    <View style={styles.activeSessionPill}>
                      <View style={styles.activeDot} />
                      <Text style={styles.activeSessionText}>JWT ACTIVO</Text>
                    </View>
                  </View>
                </View>
              </View>
            </View>

            <View style={styles.tokenCard}>
              <View style={styles.tokenHeader}>
                <Text style={styles.tokenLabel}>TOKEN JWT (MS-01 AUTH)</Text>
                <View style={styles.tokenControls}>
                  <Pressable
                    onPress={() => setShowFullToken((prev) => !prev)}
                    style={styles.tokenControlBtn}
                    accessibilityRole="button"
                  >
                    <Text style={styles.tokenControlText}>
                      {showFullToken ? 'Ocultar' : 'Ver'}
                    </Text>
                  </Pressable>
                  <Pressable
                    onPress={handleCopyToken}
                    style={[
                      styles.tokenControlBtn,
                      copiedToken && styles.tokenCopiedBtn
                    ]}
                    accessibilityRole="button"
                  >
                    <Text
                      style={[
                        styles.tokenControlText,
                        copiedToken && styles.tokenCopiedText
                      ]}
                    >
                      {copiedToken ? '¡Copiado!' : 'Copiar'}
                    </Text>
                  </Pressable>
                </View>
              </View>
              <Text style={styles.tokenValue} selectable>
                {showFullToken ? session.token : maskJwt(session.token)}
              </Text>
            </View>

            <View style={styles.envCard}>
              <View style={styles.envInfo}>
                <Text style={styles.envLabel}>
                  ENTORNO DE CONEXIÓN · {endpointLabel.toUpperCase()}
                </Text>
                <Text style={styles.envUrl} numberOfLines={1}>
                  {notificationsUrl}
                </Text>
              </View>
              <Pressable
                onPress={onToggleEnvironment}
                style={styles.outlineButton}
                accessibilityRole="button"
              >
                <Text style={styles.outlineButtonText}>
                  {environment === 'local' ? 'Cambiar a AWS' : 'Cambiar a Local'}
                </Text>
              </Pressable>
            </View>

            <Pressable
              onPress={handleLogout}
              style={styles.logoutButton}
              accessibilityRole="button"
            >
              <Text style={styles.logoutButtonText}>CERRAR SESIÓN</Text>
            </Pressable>
          </>
        )}
      </ScrollView>

      <View style={styles.bottomNav}>
        <Pressable
          onPress={() => setActiveTab('notifications')}
          style={[
            styles.navTab,
            activeTab === 'notifications' && styles.navTabActive
          ]}
          accessibilityRole="button"
        >
          <View style={styles.navLabelRow}>
            <Text
              style={[
                styles.navTabText,
                activeTab === 'notifications' && styles.navTabTextActive
              ]}
            >
              NOTIFICACIONES
            </Text>
            <View style={styles.navCountBadge}>
              <Text style={styles.navCountText}>{records.length}</Text>
            </View>
          </View>
        </Pressable>

        <Pressable
          onPress={() => setActiveTab('profile')}
          style={[
            styles.navTab,
            activeTab === 'profile' && styles.navTabActive
          ]}
          accessibilityRole="button"
        >
          <View style={styles.navLabelRow}>
            <View style={styles.activeDot} />
            <Text
              style={[
                styles.navTabText,
                activeTab === 'profile' && styles.navTabTextActive
              ]}
            >
              PERFIL / SESIÓN
            </Text>
          </View>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: {
    flex: 1,
    backgroundColor: GymFoodTheme.colors.appBg
  },
  scroll: {
    flex: 1
  },
  scrollContent: {
    padding: 16,
    gap: 14,
    paddingBottom: 24
  },
  compactHeader: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 14,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10
  },
  compactIdentity: {
    flex: 1,
    gap: 2
  },
  compactGreeting: {
    color: GymFoodTheme.colors.white,
    fontSize: 15,
    fontWeight: '900'
  },
  compactSub: {
    color: GymFoodTheme.colors.muted,
    fontSize: 11
  },
  activeSessionPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    backgroundColor: GymFoodTheme.colors.emeraldBg,
    paddingHorizontal: 9,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.pill
  },
  activeDot: {
    width: 6,
    height: 6,
    borderRadius: 3,
    backgroundColor: GymFoodTheme.colors.emerald
  },
  activeSessionText: {
    color: GymFoodTheme.colors.emerald,
    fontSize: 10,
    fontWeight: '800'
  },
  welcomeCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderLeftWidth: 4,
    borderLeftColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 16,
    gap: 12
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
    color: GymFoodTheme.colors.zincLight,
    letterSpacing: 0.4
  },
  statusBadge: {
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.sm
  },
  statusEmerald: {
    backgroundColor: GymFoodTheme.colors.emeraldBg
  },
  statusYellow: {
    backgroundColor: GymFoodTheme.colors.yellowBg
  },
  statusText: {
    fontSize: 10,
    fontWeight: '800'
  },
  statusTextEmerald: {
    color: GymFoodTheme.colors.emerald
  },
  statusTextYellow: {
    color: GymFoodTheme.colors.yellow
  },
  welcomeBody: {
    gap: 4
  },
  welcomeMessage: {
    fontSize: 14,
    fontWeight: '600',
    color: GymFoodTheme.colors.white,
    lineHeight: 20
  },
  welcomeMeta: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted
  },
  emptyWelcomeText: {
    fontSize: 12,
    color: GymFoodTheme.colors.zincLight,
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
    paddingHorizontal: 13,
    paddingVertical: 10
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
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 12,
    paddingVertical: 10,
    backgroundColor: GymFoodTheme.colors.cardElevated
  },
  outlineButtonText: {
    color: GymFoodTheme.colors.white,
    fontSize: 11,
    fontWeight: '800'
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
  historySection: {
    gap: 10
  },
  historyHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8
  },
  historyTitle: {
    fontSize: 12,
    fontWeight: '800',
    color: GymFoodTheme.colors.white,
    letterSpacing: 0.4
  },
  historyEndpoint: {
    fontSize: 10,
    color: GymFoodTheme.colors.muted,
    fontFamily: 'monospace'
  },
  loaderBox: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 22,
    alignItems: 'center',
    gap: 8
  },
  loaderText: {
    fontSize: 12,
    color: GymFoodTheme.colors.muted
  },
  emptyHistoryCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 22,
    alignItems: 'center',
    gap: 6
  },
  emptyHistoryTitle: {
    fontSize: 13,
    fontWeight: '800',
    color: GymFoodTheme.colors.white
  },
  emptyHistoryText: {
    fontSize: 12,
    color: GymFoodTheme.colors.muted,
    textAlign: 'center',
    lineHeight: 18
  },
  recordCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderLeftWidth: 4,
    borderLeftColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.md,
    padding: 14,
    gap: 5
  },
  recordHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8,
    marginBottom: 2
  },
  eventChip: {
    backgroundColor: GymFoodTheme.colors.brandBlack,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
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
    fontWeight: '800',
    color: GymFoodTheme.colors.white
  },
  recordEmail: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted
  },
  recordMessage: {
    fontSize: 13,
    color: GymFoodTheme.colors.zincLight,
    lineHeight: 19,
    marginTop: 2
  },
  recordTimestamp: {
    fontSize: 10,
    color: GymFoodTheme.colors.muted,
    marginTop: 2
  },
  profileCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 18
  },
  profileHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14
  },
  avatarCircle: {
    width: 54,
    height: 54,
    borderRadius: 27,
    backgroundColor: GymFoodTheme.colors.brandBlack,
    borderWidth: 2,
    borderColor: GymFoodTheme.colors.red,
    alignItems: 'center',
    justifyContent: 'center'
  },
  avatarText: {
    color: GymFoodTheme.colors.white,
    fontSize: 18,
    fontWeight: '900'
  },
  profileInfo: {
    flex: 1,
    gap: 4
  },
  profileName: {
    color: GymFoodTheme.colors.white,
    fontSize: 18,
    fontWeight: '900'
  },
  profileEmail: {
    color: GymFoodTheme.colors.muted,
    fontSize: 12
  },
  profileBadgesRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    marginTop: 4
  },
  rolePill: {
    backgroundColor: GymFoodTheme.colors.redBg,
    borderWidth: 1,
    borderColor: 'rgba(217, 30, 42, 0.45)',
    paddingHorizontal: 9,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.sm
  },
  rolePillText: {
    color: GymFoodTheme.colors.white,
    fontSize: 10,
    fontWeight: '800'
  },
  tokenCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 16,
    gap: 10
  },
  tokenHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8
  },
  tokenLabel: {
    color: GymFoodTheme.colors.zincLight,
    fontSize: 10,
    fontWeight: '800',
    letterSpacing: 0.4
  },
  tokenControls: {
    flexDirection: 'row',
    gap: 6
  },
  tokenControlBtn: {
    backgroundColor: GymFoodTheme.colors.cardElevated,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.sm,
    paddingHorizontal: 9,
    paddingVertical: 5
  },
  tokenCopiedBtn: {
    backgroundColor: GymFoodTheme.colors.emeraldBg,
    borderColor: 'rgba(16, 185, 129, 0.45)'
  },
  tokenControlText: {
    color: GymFoodTheme.colors.yellow,
    fontSize: 10,
    fontWeight: '800'
  },
  tokenCopiedText: {
    color: GymFoodTheme.colors.emerald
  },
  tokenValue: {
    backgroundColor: GymFoodTheme.colors.appBg,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.sm,
    padding: 10,
    color: GymFoodTheme.colors.zincLight,
    fontSize: 11,
    fontFamily: 'monospace'
  },
  envCard: {
    backgroundColor: GymFoodTheme.colors.card,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    borderRadius: GymFoodTheme.radius.lg,
    padding: 14,
    gap: 10
  },
  envInfo: {
    gap: 3
  },
  envLabel: {
    fontSize: 10,
    fontWeight: '800',
    color: GymFoodTheme.colors.zincLight
  },
  envUrl: {
    fontSize: 11,
    color: GymFoodTheme.colors.muted
  },
  logoutButton: {
    backgroundColor: GymFoodTheme.colors.red,
    borderRadius: GymFoodTheme.radius.md,
    paddingVertical: 14,
    alignItems: 'center'
  },
  logoutButtonText: {
    color: GymFoodTheme.colors.white,
    fontSize: 12,
    fontWeight: '800',
    letterSpacing: 0.6
  },
  bottomNav: {
    flexDirection: 'row',
    backgroundColor: GymFoodTheme.colors.brandBlack,
    borderTopWidth: 1,
    borderTopColor: GymFoodTheme.colors.border,
    padding: 8,
    gap: 8
  },
  navTab: {
    flex: 1,
    paddingVertical: 11,
    borderRadius: GymFoodTheme.radius.md,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: GymFoodTheme.colors.card
  },
  navTabActive: {
    backgroundColor: GymFoodTheme.colors.red
  },
  navLabelRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6
  },
  navTabText: {
    color: GymFoodTheme.colors.muted,
    fontSize: 11,
    fontWeight: '800',
    letterSpacing: 0.4
  },
  navTabTextActive: {
    color: GymFoodTheme.colors.white
  },
  navCountBadge: {
    backgroundColor: 'rgba(0, 0, 0, 0.35)',
    paddingHorizontal: 6,
    paddingVertical: 2,
    borderRadius: GymFoodTheme.radius.pill
  },
  navCountText: {
    color: GymFoodTheme.colors.white,
    fontSize: 10,
    fontWeight: '800'
  }
});
