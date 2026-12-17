# Beacon Redeemer

Beacon Redeemer is a companion plugin for **AmethystControl** that introduces the `/redeemer` command. Players can redeem minted amethyst crystals while standing within a configurable radius of a beacon. When redemption succeeds the plugin automatically notifies an external wallet service so that cryptocurrency can be transferred from the configured administrator wallet.

## Features

- Validates minted amethyst crystals against the AmethystControl ledger.
- Restricts redemption to players that are within a beacon radius (default: 33 blocks).
- Prevents duplicate payouts through per-crystal redemption tracking.
- Sends a JSON webhook to an external wallet service once the ledger is updated.

## Configuration

```yaml
redeemer:
  beacon-radius: 33

wallet:
  endpoint: "https://example.com/api/payout"  # HTTPS endpoint that initiates a payout
  auth-token: "replace-with-auth-token"        # Optional bearer token for authentication
  admin-wallet: "ADMIN_WALLET_ADDRESS"         # Wallet that funds payouts
  asset-symbol: "CRTS"                         # Display symbol for payouts
  payout-amount: 1.0                            # Amount transferred per crystal
  timeout-seconds: 15                           # HTTP timeout for payout requests
```

All wallet settings are required except `auth-token`, which may be blank when the endpoint allows anonymous requests.

## Building

```
./gradlew build
```

The compiled plugin jar will be located in `build/libs/`.

## Dependencies

- Minecraft / Paper 1.20.x API
- AmethystControl plugin (provided jar in repository)
