export const environment = {
  production: false,
  useCognito: false,
  apiBaseUrl: 'http://localhost:8081/api',
  authApiUrl: 'http://localhost:8081/api/auth',
  adminApiUrl: 'http://localhost:8081/api/admin',
  notificationApiUrl: 'http://localhost:8088/api/notifications',
  storePublicUrl: 'http://localhost:4200/tienda',
  cognito: {
    region: 'us-east-1',
    userPoolId: 'us-east-1_tpDmSufWT',
    webClientId: '2kjblkm76kskgtj1bun8foqe6d',
    hostedUiDomain: 'https://gymfood-qa-171078600470.auth.us-east-1.amazoncognito.com',
    redirectUri: 'http://localhost:4200/callback',
    logoutUri: 'http://localhost:4200/bienvenida'
  }
};
