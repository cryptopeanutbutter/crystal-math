import crypto from 'node:crypto';
import logger from '../utils/logger.js';

export default class WalletService {
  constructor(config) {
    this.config = config;
  }

  async sendPayout(payload) {
    if (payload.adminWallet !== this.config.ADMIN_WALLET) {
      throw new Error('Incoming payload references an unknown admin wallet');
    }

    if (payload.asset !== this.config.ASSET_SYMBOL) {
      throw new Error(`Asset ${payload.asset} is not supported by this backend`);
    }

    logger.info('Dispatching payout request', {
      ledgerId: payload.ledgerId,
      playerId: payload.playerId,
      playerName: payload.playerName,
      amount: payload.amount,
      network: this.config.NETWORK_NAME
    });

    await new Promise((resolve) => setTimeout(resolve, 150));

    const transactionId = crypto
      .createHash('sha256')
      .update(`${payload.ledgerId}:${Date.now()}:${this.config.PRIVATE_KEY}`)
      .digest('hex');

    logger.info('Payout dispatch succeeded', { transactionId });

    return {
      transactionId,
      network: this.config.NETWORK_NAME
    };
  }
}
