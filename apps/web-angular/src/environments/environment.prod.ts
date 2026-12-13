const cloudOrigin = 'https://3-90-161-127.sslip.io';

export const environment = {
  production: true,
  useCognito: true,
  apiBaseUrl: `${cloudOrigin}/api`,
  authApiUrl: `${cloudOrigin}/api/auth`,
  adminApiUrl: `${cloudOrigin}/api/admin`,
  notificationApiUrl: `${cloudOrigin}/api/notifications`,
  storePublicUrl: `${cloudOrigin}/tienda`,
  cognito: {
    region: 'us-east-1',
    userPoolId: 'us-east-1_3HOBmt9Tw',
    webClientId: '4h4l65f6r319vvahl96s99v28b',
    hostedUiDomain: 'https://gymfood-qa-171078600470.auth.us-east-1.amazoncognito.com',
    redirectUri: `${cloudOrigin}/callback`,
    logoutUri: `${cloudOrigin}/bienvenida`
  }
};
