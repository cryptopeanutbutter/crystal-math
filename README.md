# AmethystControl

A **Paper / Spigot** Minecraft plugin (1.20) that turns amethyst into a *controlled, farmable* resource — the base economy layer that the Egyptian-themed casino and crystal-redemption projects build on.

## What it does
- **Area-based spawning** — define named mining areas (sets of chunks) with a target crystal count in `config.yml`
- **`/spawncrystals`** — tops each area back up to its target by placing amethyst clusters on budding amethyst faces, with full logging
- **Fortune handling** — custom drop behaviour when breaking clusters with a Fortune tool
- **Growth control** — stops uncontrolled amethyst bud spread so supply stays authoritative

## Command
| Command | Permission | Description |
|---|---|---|
| `/spawncrystals` | `amethystcontrol.spawn` | Spawn crystals up to each configured area's target |

## Config
```yaml
areas:
  - id: "AreaAlpha"
    crystals: 5
    chunks: ["9,2", "9,3", "10,2", "10,3"]
```

## Build
```bash
./gradlew build      # jar lands in build/libs/
```
Requires Java 17+. Drop the jar into your server's `plugins/` folder, edit `config.yml`, and reload.
