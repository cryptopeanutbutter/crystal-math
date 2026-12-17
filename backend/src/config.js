import { env } from 'node:process';

function parsePort(value) {
  if (value === undefined || value === '') {
    return 3000;
  }

  const port = Number.parseInt(String(value), 10);
  if (!Number.isInteger(port) || port <= 0 || port > 65535) {
    throw new Error(`PORT must be an integer between 1 and 65535 (received "${value}")`);
  }

  return port;
}

function requireString(name) {
  const value = env[name];
  if (typeof value !== 'string' || value.trim() === '') {
    throw new Error(`${name} is required`);
  }

  return value;
}

function loadConfig() {
  return {
    NODE_ENV: env.NODE_ENV ?? 'development',
    PORT: parsePort(env.PORT),
    ADMIN_WALLET: requireString('ADMIN_WALLET'),
    PRIVATE_KEY: requireString('PRIVATE_KEY'),
    ASSET_SYMBOL: requireString('ASSET_SYMBOL'),
    NETWORK_NAME: env.NETWORK_NAME ?? 'testnet'
  };
}

const config = loadConfig();

export { loadConfig };
export default config;
