import test from 'node:test';
import assert from 'node:assert/strict';
import { once } from 'node:events';
import { promises as fs } from 'node:fs';
import { fileURLToPath } from 'node:url';

const ledgerFilePath = fileURLToPath(new URL('../data/ledgers.json', import.meta.url));
const ledgerDirPath = fileURLToPath(new URL('../data', import.meta.url));

async function createServer() {
  const { createServer: buildServer } = await import('../src/server.js');
  return buildServer();
}

async function startServer(server) {
  server.listen(0);
  await once(server, 'listening');
  const address = server.address();
  if (!address || typeof address === 'string') {
    throw new Error('Unable to determine server address');
  }

  return { server, baseUrl: `http://127.0.0.1:${address.port}` };
}

async function cleanup(server) {
  server.close();
  await once(server, 'close');
  await fs.rm(ledgerFilePath, { force: true });
  await fs.rm(ledgerDirPath, { recursive: true, force: true });
}

test('processes a payout and records the ledger', async () => {
  process.env.ADMIN_WALLET = 'test-wallet';
  process.env.PRIVATE_KEY = 'test-private-key';
  process.env.ASSET_SYMBOL = 'CRYSTAL';
  process.env.NETWORK_NAME = 'integration-testnet';
  delete process.env.PORT;

  await fs.rm(ledgerFilePath, { force: true });
  await fs.rm(ledgerDirPath, { recursive: true, force: true });

  const server = await createServer();
  const { baseUrl } = await startServer(server);

  const response = await fetch(`${baseUrl}/payouts`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      ledgerId: '1bde4ec8-1af0-4c0d-8d3b-9e26e816c511',
      playerId: '60b65278-029f-4f5d-86e8-f6b8b3f8f6d5',
      playerName: 'IntegrationTester',
      adminWallet: 'test-wallet',
      asset: 'CRYSTAL',
      amount: 1
    })
  });

  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.message, 'Payout dispatched');
  assert.equal(body.network, 'integration-testnet');
  assert.ok(typeof body.transactionId === 'string' && body.transactionId.length > 0);

  const ledgerContents = JSON.parse(await fs.readFile(ledgerFilePath, 'utf8'));
  assert.equal(ledgerContents['1bde4ec8-1af0-4c0d-8d3b-9e26e816c511'].status, 'sent');

  await cleanup(server);
});

test('prevents duplicate payouts for the same ledger', async () => {
  process.env.ADMIN_WALLET = 'test-wallet';
  process.env.PRIVATE_KEY = 'test-private-key';
  process.env.ASSET_SYMBOL = 'CRYSTAL';
  process.env.NETWORK_NAME = 'integration-testnet';
  delete process.env.PORT;

  await fs.rm(ledgerFilePath, { force: true });
  await fs.rm(ledgerDirPath, { recursive: true, force: true });

  const server = await createServer();
  const { baseUrl } = await startServer(server);

  const payload = {
    ledgerId: 'c4c8ad3d-124f-4a8c-a2e9-d5f6f4c7bc29',
    playerId: 'f57e9802-4783-4c2a-9a8d-7c8d50d2c833',
    playerName: 'DupTester',
    adminWallet: 'test-wallet',
    asset: 'CRYSTAL',
    amount: 2
  };

  const first = await fetch(`${baseUrl}/payouts`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  assert.equal(first.status, 200);

  const duplicate = await fetch(`${baseUrl}/payouts`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  assert.equal(duplicate.status, 409);
  const duplicateBody = await duplicate.json();
  assert.equal(duplicateBody.message, 'Ledger has already been redeemed');

  await cleanup(server);
});

test('records failures when the wallet rejects the payload', async () => {
  process.env.ADMIN_WALLET = 'test-wallet';
  process.env.PRIVATE_KEY = 'test-private-key';
  process.env.ASSET_SYMBOL = 'CRYSTAL';
  process.env.NETWORK_NAME = 'integration-testnet';
  delete process.env.PORT;

  await fs.rm(ledgerFilePath, { force: true });
  await fs.rm(ledgerDirPath, { recursive: true, force: true });

  const server = await createServer();
  const { baseUrl } = await startServer(server);

  const response = await fetch(`${baseUrl}/payouts`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      ledgerId: '4f83ec52-8ef2-4e42-86ba-05317f411233',
      playerId: 'e7e7f8bf-33ff-45a6-af62-74cb0f46f266',
      playerName: 'FailureCase',
      adminWallet: 'test-wallet',
      asset: 'UNSUPPORTED',
      amount: 1
    })
  });

  assert.equal(response.status, 502);
  const body = await response.json();
  assert.equal(body.message, 'Failed to dispatch payout');

  const ledgerContents = JSON.parse(await fs.readFile(ledgerFilePath, 'utf8'));
  assert.equal(ledgerContents['4f83ec52-8ef2-4e42-86ba-05317f411233'].status, 'failed');

  await cleanup(server);
});
