import React, { useEffect, useMemo, useState } from 'react';
import { StatusBar } from 'expo-status-bar';
import {
  Platform,
  SafeAreaView,
  StyleSheet,
  Text,
  View,
  useWindowDimensions
} from 'react-native';
import { UserSession } from './src/domain/model/UserSession';
import { ApiEnvironment } from './src/infrastructure/adapter/out/config/ApiEndpointStrategy';
import { DashboardNotificationsScreen } from './src/infrastructure/adapter/in/ui/DashboardNotificationsScreen';
import { LoginScreen } from './src/infrastructure/adapter/in/ui/LoginScreen';
import { RegisterScreen } from './src/infrastructure/adapter/in/ui/RegisterScreen';
import { GymFoodTheme } from './src/infrastructure/adapter/in/ui/theme';
import { createMobileAppContainer } from './src/infrastructure/config/AppContainer';

type AuthViewMode = 'login' | 'register';

export default function App(): React.JSX.Element {
  const container = useMemo(() => createMobileAppContainer(), []);
  const [session, setSession] = useState<UserSession | null>(null);
  const [authView, setAuthView] = useState<AuthViewMode>('login');
  const [environment, setEnvironment] = useState<ApiEnvironment>(() =>
    container.endpointContext.getEnvironment()
  );
  const { width, height } = useWindowDimensions();
  const isDesktopViewport = width > 460;

  useEffect(() => {
    let mounted = true;
    void container.logoutUseCase.restoreSession().then((restored) => {
      if (mounted && restored) {
        setSession(restored);
      }
    });
    return () => {
      mounted = false;
    };
  }, [container]);

  const handleToggleEnvironment = (): void => {
    const next: ApiEnvironment = environment === 'local' ? 'cloud' : 'local';
    container.endpointContext.setEnvironment(next);
    setEnvironment(next);
  };

  const activeEndpoints = container.endpointContext.getEndpoints();

  return (
    <View
      style={[
        styles.outerBackdrop,
        isDesktopViewport && styles.outerBackdropDesktop
      ]}
    >
      <SafeAreaView
        style={[
          styles.phoneShell,
          isDesktopViewport && [
            styles.phoneShellDesktop,
            { maxHeight: Math.max(640, Math.min(860, height - 32)) }
          ]
        ]}
      >
        <StatusBar style="light" />
        <View style={styles.topBar}>
          <View style={styles.brandRow}>
            <Text style={styles.brandText}>
              GYM<Text style={styles.brandRed}>FOOD</Text>
            </Text>
            <Text style={styles.brandSub}>UIO · MOBILE</Text>
          </View>
          <View
            style={[
              styles.envPill,
              environment === 'local' ? styles.envPillLocal : styles.envPillCloud
            ]}
          >
            <View
              style={[
                styles.envDot,
                environment === 'local'
                  ? styles.envDotLocal
                  : styles.envDotCloud
              ]}
            />
            <Text style={styles.envPillText}>
              {environment === 'local' ? 'LOCAL' : 'AWS ALB'}
            </Text>
          </View>
        </View>

        <View style={styles.screenBody}>
          {session ? (
            <DashboardNotificationsScreen
              session={session}
              getNotificationsUseCase={container.getNotificationsUseCase}
              logoutUseCase={container.logoutUseCase}
              environment={environment}
              endpointLabel={activeEndpoints.label}
              notificationsUrl={activeEndpoints.notificationsBaseUrl}
              onToggleEnvironment={handleToggleEnvironment}
              onLoggedOut={() => setSession(null)}
            />
          ) : authView === 'login' ? (
            <LoginScreen
              loginUseCase={container.loginUseCase}
              environment={environment}
              endpointLabel={activeEndpoints.label}
              endpointUrl={activeEndpoints.authBaseUrl}
              cognitoConfig={activeEndpoints.cognito}
              onToggleEnvironment={handleToggleEnvironment}
              onLoginSuccess={(authenticated) => setSession(authenticated)}
              onNavigateToRegister={() => setAuthView('register')}
            />
          ) : (
            <RegisterScreen
              registerUseCase={container.registerUseCase}
              environment={environment}
              endpointLabel={activeEndpoints.label}
              endpointUrl={activeEndpoints.authBaseUrl}
              onToggleEnvironment={handleToggleEnvironment}
              onRegisterSuccess={(authenticated) => setSession(authenticated)}
              onNavigateToLogin={() => setAuthView('login')}
            />
          )}
        </View>
      </SafeAreaView>
    </View>
  );
}

const styles = StyleSheet.create({
  outerBackdrop: {
    flex: 1,
    backgroundColor: GymFoodTheme.colors.outerBackdrop
  },
  outerBackdropDesktop: {
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 16,
    paddingHorizontal: 16
  },
  phoneShell: {
    flex: 1,
    width: '100%',
    backgroundColor: GymFoodTheme.colors.appBg
  },
  phoneShellDesktop: {
    maxWidth: 430,
    borderRadius: GymFoodTheme.radius.phone,
    borderWidth: 1,
    borderColor: GymFoodTheme.colors.border,
    overflow: 'hidden',
    ...Platform.select({
      web: {
        boxShadow: '0 24px 60px rgba(0, 0, 0, 0.65)'
      },
      default: {
        shadowColor: '#000000',
        shadowOpacity: 0.5,
        shadowRadius: 24,
        shadowOffset: { width: 0, height: 12 },
        elevation: 16
      }
    })
  },
  topBar: {
    backgroundColor: GymFoodTheme.colors.brandBlack,
    borderBottomWidth: 2,
    borderBottomColor: GymFoodTheme.colors.red,
    paddingHorizontal: 16,
    paddingVertical: 11,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between'
  },
  brandRow: {
    flexDirection: 'row',
    alignItems: 'baseline',
    gap: 8
  },
  brandText: {
    fontSize: 20,
    fontWeight: '900',
    color: GymFoodTheme.colors.white,
    letterSpacing: 1
  },
  brandRed: {
    color: GymFoodTheme.colors.red
  },
  brandSub: {
    fontSize: 10,
    fontWeight: '700',
    color: GymFoodTheme.colors.muted,
    letterSpacing: 1
  },
  envPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 9,
    paddingVertical: 4,
    borderRadius: GymFoodTheme.radius.pill,
    borderWidth: 1
  },
  envPillLocal: {
    backgroundColor: GymFoodTheme.colors.emeraldBg,
    borderColor: 'rgba(16, 185, 129, 0.35)'
  },
  envPillCloud: {
    backgroundColor: GymFoodTheme.colors.yellowBg,
    borderColor: 'rgba(250, 204, 21, 0.35)'
  },
  envDot: {
    width: 6,
    height: 6,
    borderRadius: 3
  },
  envDotLocal: {
    backgroundColor: GymFoodTheme.colors.emerald
  },
  envDotCloud: {
    backgroundColor: GymFoodTheme.colors.yellow
  },
  envPillText: {
    fontSize: 10,
    fontWeight: '800',
    color: GymFoodTheme.colors.white
  },
  screenBody: {
    flex: 1,
    backgroundColor: GymFoodTheme.colors.appBg
  }
});
