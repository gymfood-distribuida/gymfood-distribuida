import React, { useEffect, useMemo, useState } from 'react';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaView, StyleSheet, Text, View } from 'react-native';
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
    <SafeAreaView style={styles.safeArea}>
      <StatusBar style="light" />
      <View style={styles.topStrip}>
        <Text style={styles.topStripText}>
          DESDE 2018 · QUITO · SUPLEMENTOS Y VITAMINAS
        </Text>
      </View>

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
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: {
    flex: 1,
    backgroundColor: GymFoodTheme.colors.bg
  },
  topStrip: {
    backgroundColor: GymFoodTheme.colors.black,
    paddingVertical: 7,
    paddingHorizontal: 12,
    alignItems: 'center'
  },
  topStripText: {
    color: GymFoodTheme.colors.white,
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.8
  }
});
