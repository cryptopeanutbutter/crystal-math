# CrystalMath

A **Minecraft (Paper/Spigot 1.20) economy toolkit** built around amethyst as a controlled, mintable, redeemable resource — plus an optional payout backend. This repo bundles the whole CrystalMath stack:

| Folder | What it is |
|---|---|
| [`AmethystControl/`](AmethystControl/) | The core plugin — controlled crystal spawning, area claims, and a minted-crystal ledger |
| [`beacon-redeemer/`](beacon-redeemer/) | Companion plugin — redeem crystals near a beacon, firing a payout webhook |
| [`backend/`](backend/) | Dependency-free Node service that receives the webhook and dispatches payouts |

> ⚠️ Experimental / for learning. Treat the payout path as a **simulation** unless you wire it to a real, secured service — and never commit real keys.

---

## 1. AmethystControl (core plugin)
Turns amethyst into a *controlled, farmable* resource.

- **Area-based spawning** — define named mining areas (sets of chunks) with a target crystal count in `config.yml`
- **`/spawncrystals`** — tops each area back up to its target on budding-amethyst faces, with logging
- **Fortune handling** and **growth control** so supply stays authoritative

```bash
cd AmethystControl && ./gradlew build   # jar in build/libs/
```

## 2. beacon-redeemer (companion plugin)
Adds `/redeemer`: validates a minted crystal against the AmethystControl ledger, requires the player to be within a beacon radius (default 33 blocks), blocks double-redemption, and POSTs a JSON webhook to the backend.

```bash
cd beacon-redeemer && ./gradlew build   # jar in build/libs/
```
Depends on Paper 1.20.x and the AmethystControl plugin (built jar included at the repo root for convenience).

## 3. backend (payout service)
A dependency-free Node HTTP API that receives the redemption webhook, records it to a JSON ledger (so a redemption can't pay out twice), and dispatches a payout. Endpoints: `GET /health`, `POST /payouts`.

```bash
cd backend && npm run dev     # configure ADMIN_WALLET / PRIVATE_KEY / etc. via env
npm test
```

---

## Requirements
- Java 17+ and Paper/Spigot 1.20.x for the plugins
- Node.js for the backend
