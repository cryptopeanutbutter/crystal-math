import logger from '../utils/logger.js';

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

function validatePayload(body) {
  const errors = {};

  if (typeof body.ledgerId !== 'string' || !uuidPattern.test(body.ledgerId)) {
    errors.ledgerId = 'ledgerId must be a valid UUID string';
  }

  if (typeof body.playerId !== 'string' || !uuidPattern.test(body.playerId)) {
    errors.playerId = 'playerId must be a valid UUID string';
  }

  if (typeof body.playerName !== 'string' || body.playerName.trim() === '') {
    errors.playerName = 'playerName is required';
  }

  if (typeof body.adminWallet !== 'string' || body.adminWallet.trim() === '') {
    errors.adminWallet = 'adminWallet is required';
  }

  if (typeof body.asset !== 'string' || body.asset.trim() === '') {
    errors.asset = 'asset is required';
  }

  if (typeof body.amount !== 'number' || Number.isNaN(body.amount) || body.amount <= 0) {
    errors.amount = 'amount must be a positive number';
  }

  if (Object.keys(errors).length > 0) {
    return { ok: false, errors };
  }

  return { ok: true };
}

async function handlePayout({ body, ledgerStore, walletService, res }) {
  const validation = validatePayload(body);
  if (!validation.ok) {
    res.statusCode = 400;
    res.setHeader('Content-Type', 'application/json');
    res.end(
      JSON.stringify({
        message: 'Invalid payout payload',
        errors: validation.errors
      })
    );
    return;
  }

  const existing = await ledgerStore.get(body.ledgerId);
  if (existing?.status === 'sent') {
    res.statusCode = 409;
    res.setHeader('Content-Type', 'application/json');
    res.end(
      JSON.stringify({
        message: 'Ledger has already been redeemed',
        ledger: existing
      })
    );
    return;
  }

  const now = new Date().toISOString();
  const pendingEntry = { ...body, status: 'pending', updatedAt: now };
  await ledgerStore.upsert(pendingEntry);

  try {
    const result = await walletService.sendPayout(body);
    const successEntry = { ...body, status: 'sent', updatedAt: new Date().toISOString() };
    await ledgerStore.upsert(successEntry);

    res.statusCode = 200;
    res.setHeader('Content-Type', 'application/json');
    res.end(
      JSON.stringify({
        message: 'Payout dispatched',
        transactionId: result.transactionId,
        network: result.network
      })
    );
  } catch (error) {
    const failureEntry = {
      ...body,
      status: 'failed',
      updatedAt: new Date().toISOString(),
      lastError: error instanceof Error ? error.message : 'Unknown error'
    };
    await ledgerStore.upsert(failureEntry);

    logger.error('Failed to dispatch payout', {
      ledgerId: body.ledgerId,
      error: failureEntry.lastError
    });

    res.statusCode = 502;
    res.setHeader('Content-Type', 'application/json');
    res.end(
      JSON.stringify({
        message: 'Failed to dispatch payout',
        error: failureEntry.lastError
      })
    );
  }
}

export { handlePayout };
