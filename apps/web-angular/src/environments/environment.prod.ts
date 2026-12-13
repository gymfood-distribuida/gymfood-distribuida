const cloudOrigin = 'https://98-87-17-127.sslip.io';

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
    userPoolId: 'us-east-1_8c8JY3jo8',
    webClientId: '6fb7l53gencoa98je1r0plc807',
    hostedUiDomain: 'https://gymfood-qa-690132222328.auth.us-east-1.amazoncognito.com',
    redirectUri: `${cloudOrigin}/callback`,
    logoutUri: `${cloudOrigin}/bienvenida`
  }
};
