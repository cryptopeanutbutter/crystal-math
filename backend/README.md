# Crystal Redemption Backend

This backend pairs with the `BeaconRedeemer` Minecraft plugin and provides a minimal HTTP API that executes payouts when a crystal redemption webhook is received.

## Features

- Validates incoming webhook payloads without external dependencies so the service can run in restricted environments.
- Persists payout attempts to a JSON ledger to avoid paying the same redemption twice.
- Simulates wallet transfers using a configured administrator private key (replaceable with a real chain integration).
- Provides `/health` and `/payouts` endpoints for monitoring and webhook delivery.

## Getting started

1. Configure the required environment variables. The service reads directly from the environment and does not require a `.env` file, but you may create one and load it before starting the server.

   ```dotenv
   ADMIN_WALLET=wallet-address-goes-here
   PRIVATE_KEY=replace-me
   ASSET_SYMBOL=CRYSTAL
   PORT=3000
   NETWORK_NAME=testnet
   ```

2. Start the development server:

   ```bash
   npm run dev
   ```

3. In production, run the server normally:

   ```bash
   npm start
   ```

## API

### `GET /health`
Simple liveness check returning the configured network name.

### `POST /payouts`
Dispatches a payout for a redeemed crystal.

Request body:
```json
{
  "ledgerId": "uuid",
  "playerId": "uuid",
  "playerName": "Steve",
  "adminWallet": "wallet-address-goes-here",
  "asset": "CRYSTAL",
  "amount": 1
}
```

Successful response:
```json
{
  "message": "Payout dispatched",
  "transactionId": "...",
  "network": "testnet"
}
```

If the ledger has already been redeemed the service responds with HTTP `409` to prevent duplicate payouts.

## Testing

The project intentionally avoids third-party packages, so there is no install step required before running tests. Execute the automated suite with:

```bash
npm test
```

The tests exercise the payout endpoint, duplicate detection, and error handling using Node's built-in test runner.
