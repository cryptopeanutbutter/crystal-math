import http from 'node:http';
import { parse } from 'node:url';
import config from './config.js';
import logger from './utils/logger.js';
import LedgerStore from './services/ledgerStore.js';
import WalletService from './services/walletService.js';
import { handlePayout } from './routes/payouts.js';

async function readJsonBody(req) {
  const chunks = [];
  for await (const chunk of req) {
    chunks.push(chunk);
  }

  if (chunks.length === 0) {
    return {};
  }

  try {
    return JSON.parse(Buffer.concat(chunks).toString('utf8'));
  } catch {
    throw new Error('Request body must be valid JSON');
  }
}

function sendJson(res, statusCode, payload) {
  res.statusCode = statusCode;
  res.setHeader('Content-Type', 'application/json');
  res.end(JSON.stringify(payload));
}

function createRequestHandler({ ledgerStore, walletService }) {
  return async (req, res) => {
    const { method, url } = req;
    const parsedUrl = parse(url, true);

    if (method === 'GET' && parsedUrl.pathname === '/health') {
      sendJson(res, 200, { status: 'ok', network: config.NETWORK_NAME });
      return;
    }

    if (method === 'POST' && parsedUrl.pathname === '/payouts') {
      try {
        const body = await readJsonBody(req);
        await handlePayout({ body, ledgerStore, walletService, res });
      } catch (error) {
        const message = error instanceof Error ? error.message : 'Unexpected error';
        sendJson(res, 400, { message });
      }
      return;
    }

    res.statusCode = 404;
    res.end();
  };
}

function createServer() {
  const ledgerStore = new LedgerStore();
  const walletService = new WalletService(config);
  const handler = createRequestHandler({ ledgerStore, walletService });

  return http.createServer((req, res) => {
    handler(req, res).catch((error) => {
      logger.error('Unhandled error occurred', { error: error?.message });
      sendJson(res, 500, { message: 'Internal server error' });
    });
  });
}

export { createServer, createRequestHandler };
