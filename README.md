# Jett SMP Plugins

Java plugins for **Minecraft Java 1.21.11 on Purpur**.

## SoulMace

Every player receives a permanent, owner-bound, unbreakable Soul Mace. PvP kills grant XP, increase permanent kill totals and build a temporary streak. Death resets only the streak; levels, points and purchased upgrades persist in `plugins/JettMace/players.yml`.

### Progression and upgrades

- XP per player kill and configurable XP thresholds.
- Mace levels increase its base damage bonus.
- Every level gained grants **1 upgrade point**.
- Upgrade points are permanent and saved between restarts.
- Four upgrade paths, each with a real gameplay effect:
  - **Soul Power** (max 10): +1.5% mace damage per rank.
  - **Soul Harvest** (max 10): +2 XP per player kill per rank.
  - **Soul Guard** (max 10): -1% incoming damage per rank while carrying your mace.
  - **Soul Momentum** (max 5): +0.5% mace damage per rank for every 5 kills in your current streak.
- Upgrade prices scale with rank: the next rank costs current rank + 1 points.
- The GUI shows current rank, effects, cost, available points and purchase feedback.

### Blue GUI

`/soulmace` opens the main menu:
- Your Mace: level, kills, XP, streak and damage bonus.
- Progression: level milestones.
- Upgrade Workshop: purchase and manage permanent upgrades.
- Abilities: inspect active effects.
- Milestones: kill achievements.
- Leaderboard: top players by permanent kills.
- Settings: saved notification and level-up sound toggles.
- Admin Panel: operator-only config reload and plugin information.

### Commands

| Command | Description | Permission |
|---|---|---|
| `/soulmace` | Open the Soul Mace GUI. | Everyone |
| `/smace` | Alias for `/soulmace`. | Everyone |
| `/mace` | Alias for `/soulmace`. | Everyone |
| `/soulmace reload` | Reload the plugin configuration. | `jettmace.admin` (operator by default) |
| `/soulmace test` | Show testing commands. | `jettmace.test` (operator by default) |
| `/soulmace test give <player>` | Give an online player their own owner-bound Soul Mace if they do not already have one. | `jettmace.test` |
| `/soulmace test mannequin` | Spawn a 100-HP test mannequin. Defeating it counts as a Soul Mace test kill and awards normal kill XP/progression. It respawns after 2 seconds. | `jettmace.test` |
| `/soulmace test remove` | Remove all Soul Mace test mannequins in your current world. | `jettmace.test` |

The commands must be run by a player in-game. The testing commands are operator-only by default.

## Build

Requirements: JDK 21 and Gradle 8.10 or newer.

```bash
gradle :soulmace:build
```

The JAR is created at `soulmace/build/libs/soulmace-1.0.0.jar`. Put it in the server's `plugins` directory and restart the server.

The GitHub Actions workflow builds from `main` and uploads the JAR as the **JettMace** artifact.
