import Keycloak from 'keycloak-js';

const keycloakConfig = {
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'kobatrust',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'kobatrust-web',
};

export const keycloak = new Keycloak(keycloakConfig);

export const initKeycloak = async () => {
  try {
    const authenticated = await keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false,
    });
    return authenticated;
  } catch (error) {
    console.error('Keycloak init failed:', error);
    throw error;
  }
};

export const getToken = () => keycloak.token;
export const getUserRole = () => {
  const roles = keycloak.realmAccess?.roles || [];
  if (roles.includes('TREASURER') || roles.includes('ADMIN')) return 'TREASURER';
  if (roles.includes('MEMBER')) return 'MEMBER';
  return 'UNKNOWN';
};
